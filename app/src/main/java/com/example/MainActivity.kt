package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.billing.BillingViewModel
import com.example.billing.CafePreferencesRepository
import com.example.data.JeeteshwarCafeDatabase
import com.example.data.RoomCafeRepository
import com.example.security.DataStoreAuthCredentialStore
import com.example.ui.JeeteshwarCafeApp
import com.example.ui.theme.JeeteshwarCafeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencesRepository = CafePreferencesRepository(applicationContext)
        val authCredentialStore = DataStoreAuthCredentialStore(applicationContext)
        val cafeDatabase = JeeteshwarCafeDatabase.getInstance(applicationContext)
        val cafeDataRepository = RoomCafeRepository(cafeDatabase.cafeDao())
        setContent {
            JeeteshwarCafeTheme {
                val billingViewModel: BillingViewModel = viewModel(
                    factory = BillingViewModel.factory(
                        preferencesRepository = preferencesRepository,
                        authCredentialStore = authCredentialStore,
                        cafeDataRepository = cafeDataRepository
                    )
                )
                JeeteshwarCafeApp(viewModel = billingViewModel)
            }
        }
    }
}
