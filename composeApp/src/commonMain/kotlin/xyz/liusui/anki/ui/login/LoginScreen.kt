package xyz.liusui.anki.ui.login

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun LoginScreen(
    onNavigateToHome: () -> Unit,
    viewModel: LoginViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                LoginContract.Effect.NavigateToHome -> onNavigateToHome()
                is LoginContract.Effect.ShowToast -> {
                    // In a real app, use a Snackbar or a Toast
                    println("Effect: ${effect.message}")
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Welcome to AnkiChat",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = state.phone,
                onValueChange = { viewModel.handleIntent(LoginContract.Intent.UpdatePhone(it)) },
                label = { Text("Phone Number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !state.isLoading
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.smsCode,
                    onValueChange = { viewModel.handleIntent(LoginContract.Intent.UpdateSmsCode(it)) },
                    label = { Text("Verification Code") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = !state.isLoading
                )
                Button(
                    onClick = { viewModel.handleIntent(LoginContract.Intent.RequestSmsCode) },
                    enabled = !state.isLoading && state.phone.isNotEmpty()
                ) {
                    Text("Get Code")
                }
            }

            Button(
                onClick = { viewModel.handleIntent(LoginContract.Intent.Login) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading && state.phone.isNotEmpty() && state.smsCode.isNotEmpty(),
                shape = MaterialTheme.shapes.medium
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Login")
                }
            }
        }
    }
}
