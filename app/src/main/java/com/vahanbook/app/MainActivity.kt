package com.vahanbook.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.ui.navigation.VahanBookNavHost
import com.vahanbook.app.ui.theme.VahanBookTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VahanBookTheme {
                val app = application as VahanBookApplication
                val authViewModel: AuthViewModel = viewModel(
                    factory = AuthViewModel.provideFactory(app.authRepository)
                )
                VahanBookNavHost(
                    authViewModel = authViewModel,
                    repository = app.repository
                )
            }
        }
    }
}