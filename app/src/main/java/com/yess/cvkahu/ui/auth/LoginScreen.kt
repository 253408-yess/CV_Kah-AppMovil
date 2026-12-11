package com.yess.cvkahu.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.ui.components.KahuButton
import com.yess.cvkahu.ui.components.KahuLogo
import com.yess.cvkahu.ui.components.KahuTextField

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: (String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val uiState by viewModel.uiState.collectAsState()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            KahuLogo(size = 90.dp)
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "KAHÚ",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Centro Veterinario y Clínica",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            KahuTextField(
                value = email,
                onValueChange = { email = it },
                label = "Correo Electrónico"
            )

            Spacer(modifier = Modifier.height(16.dp))

            KahuTextField(
                value = password,
                onValueChange = { password = it },
                label = "Contraseña",
                visualTransformation = PasswordVisualTransformation()
            )

            Spacer(modifier = Modifier.height(20.dp))

            when (uiState) {
                is AuthUiState.Loading -> {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                is AuthUiState.Error -> {
                    Text(
                        text = (uiState as AuthUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                is AuthUiState.Success -> {
                    LaunchedEffect((uiState as AuthUiState.Success).user) {
                        onLoginSuccess((uiState as AuthUiState.Success).user.role)
                    }
                }
                else -> {}
            }

            KahuButton(
                text = "Iniciar Sesión",
                onClick = { viewModel.login(email, password) },
                enabled = email.isNotBlank() && password.isNotBlank() && uiState !is AuthUiState.Loading
            )

            Spacer(modifier = Modifier.height(12.dp))

            TextButton(onClick = onNavigateToRegister, enabled = uiState !is AuthUiState.Loading) {
                Text(
                    text = "¿No tienes cuenta? Regístrate aquí",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
