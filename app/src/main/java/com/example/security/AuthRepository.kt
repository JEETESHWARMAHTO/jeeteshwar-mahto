package com.example.security

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.cafeAuthDataStore by preferencesDataStore(name = "jeeteshwar_cafe_auth")

interface AuthCredentialStore {
    val credentialsFlow: Flow<StoredCredentials>
    suspend fun saveAdminAccount(username: String, passwordHash: String)
    suspend fun saveStaffAccount(username: String, passwordHash: String)
}

class DataStoreAuthCredentialStore(private val context: Context) : AuthCredentialStore {

    private object Keys {
        val ADMIN_USER = stringPreferencesKey("admin_username")
        val ADMIN_HASH = stringPreferencesKey("admin_password_hash")
        val STAFF_USER = stringPreferencesKey("staff_username")
        val STAFF_HASH = stringPreferencesKey("staff_password_hash")
    }

    override val credentialsFlow: Flow<StoredCredentials> = context.cafeAuthDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            StoredCredentials(
                adminUsername = prefs[Keys.ADMIN_USER].orEmpty(),
                adminPasswordHash = prefs[Keys.ADMIN_HASH].orEmpty(),
                staffUsername = prefs[Keys.STAFF_USER].orEmpty(),
                staffPasswordHash = prefs[Keys.STAFF_HASH].orEmpty()
            )
        }

    override suspend fun saveAdminAccount(username: String, passwordHash: String) {
        context.cafeAuthDataStore.edit { prefs ->
            prefs[Keys.ADMIN_USER] = username
            prefs[Keys.ADMIN_HASH] = passwordHash
        }
    }

    override suspend fun saveStaffAccount(username: String, passwordHash: String) {
        context.cafeAuthDataStore.edit { prefs ->
            prefs[Keys.STAFF_USER] = username
            prefs[Keys.STAFF_HASH] = passwordHash
        }
    }
}

/**
 * Pure authentication verifier & rate-limiter separated from Android Context
 * so login rules, PBKDF2 password checks, and lockout protection are 100% unit-testable.
 */
object AuthLogic {
    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 30_000L

    sealed interface AuthOutcome {
        data class Success(val session: ActiveSession) : AuthOutcome
        data class Failure(val message: String, val failedAttempts: Int, val lockoutUntilMillis: Long) : AuthOutcome
    }

    fun validateNewPassword(password: String): String? {
        return when {
            password.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least $MIN_PASSWORD_LENGTH characters."
            password.isBlank() ->
                "Password cannot be blank."
            else -> null
        }
    }

    fun authenticate(
        role: UserRole,
        rawUsername: String,
        password: String,
        credentials: StoredCredentials,
        currentFailedAttempts: Int,
        lockoutUntilMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): AuthOutcome {
        if (nowMillis < lockoutUntilMillis) {
            val secondsLeft = ((lockoutUntilMillis - nowMillis) / 1000L) + 1L
            return AuthOutcome.Failure(
                message = "Too many failed attempts. Try again in ${secondsLeft}s.",
                failedAttempts = currentFailedAttempts,
                lockoutUntilMillis = lockoutUntilMillis
            )
        }

        val username = InputSanitizer.sanitizeUsername(rawUsername)
        if (username.isEmpty() || password.isEmpty()) {
            return AuthOutcome.Failure(
                message = "Please enter both username and password.",
                failedAttempts = currentFailedAttempts,
                lockoutUntilMillis = 0L
            )
        }

        val expectedUser: String
        val expectedHash: String
        when (role) {
            UserRole.ADMIN -> {
                if (!credentials.isAdminConfigured) {
                    return AuthOutcome.Failure("Admin account is not set up yet.", 0, 0L)
                }
                expectedUser = credentials.adminUsername
                expectedHash = credentials.adminPasswordHash
            }
            UserRole.STAFF -> {
                if (!credentials.isStaffConfigured) {
                    return AuthOutcome.Failure(
                        "No Staff account exists yet. Ask Admin to create one in Settings.",
                        0,
                        0L
                    )
                }
                expectedUser = credentials.staffUsername
                expectedHash = credentials.staffPasswordHash
            }
        }

        val usernameMatches = username.equals(expectedUser, ignoreCase = true)
        val passwordMatches = PasswordHasher.verifyPassword(password, expectedHash)

        if (usernameMatches && passwordMatches) {
            val session = ActiveSession(
                sessionToken = PasswordHasher.generateSessionToken(),
                username = expectedUser,
                role = role,
                loginTimestampMillis = nowMillis
            )
            return AuthOutcome.Success(session)
        }

        val nextAttempts = currentFailedAttempts + 1
        val nextLockout = if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
            nowMillis + LOCKOUT_DURATION_MS
        } else {
            0L
        }
        val msg = if (nextLockout > 0L) {
            "Too many failed attempts. Locked for 30 seconds."
        } else {
            "Invalid ${role.label} username or password."
        }
        return AuthOutcome.Failure(
            message = msg,
            failedAttempts = nextAttempts,
            lockoutUntilMillis = nextLockout
        )
    }
}
