package com.vahanbook.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.ui.auth.BiometricLockScreen
import com.vahanbook.app.ui.auth.ChangePasswordDialog
import com.vahanbook.app.ui.auth.LoginScreen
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
                val authState by authViewModel.uiState.collectAsState()
                var showChangePassword by rememberSaveable { mutableStateOf(false) }

                when {
                    !authState.isAuthenticated -> {
                        LoginScreen(
                            uiState = authState,
                            onSignIn = authViewModel::signIn,
                            onSendPasswordReset = authViewModel::sendPasswordReset,
                            onClearMessages = authViewModel::clearMessages
                        )
                    }

                    !authState.isUnlocked -> {
                        BiometricLockScreen(
                            userEmail = authState.userEmail,
                            errorMessage = authState.errorMessage,
                            onUnlocked = authViewModel::onBiometricUnlocked,
                            onBiometricError = authViewModel::onBiometricError,
                            onNoDeviceLockFallback = {
                                authViewModel.fallbackToPasswordLogin()
                            },
                            onSignOut = authViewModel::signOut
                        )
                    }

                    else -> {
                        UnlockedPlaceholderScreen(
                            userEmail = authState.userEmail,
                            onOpenChangePassword = {
                                authViewModel.clearMessages()
                                showChangePassword = true
                            },
                            onSignOut = authViewModel::signOut
                        )

                        if (showChangePassword) {
                            ChangePasswordDialog(
                                isLoading = authState.isLoading,
                                errorMessage = authState.errorMessage,
                                statusMessage = authState.statusMessage,
                                onDismiss = { showChangePassword = false },
                                onSubmit = authViewModel::changePassword,
                                onClearMessages = authViewModel::clearMessages
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockedPlaceholderScreen(
    userEmail: String?,
    onOpenChangePassword: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "VahanBook",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Signed in as ${userEmail ?: "Partner"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onOpenChangePassword,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Change Password")
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign Out")
            }
        }
    }
}