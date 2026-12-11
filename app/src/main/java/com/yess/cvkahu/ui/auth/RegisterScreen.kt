package com.yess.cvkahu.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.yess.cvkahu.domain.model.UserRoles
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.ui.components.KahuButton
import com.yess.cvkahu.ui.components.KahuTextField

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onRegisterSuccess: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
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
            Text(
                text = "Registro KAHÚ",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))

            KahuTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nombre Completo"
            )
            Spacer(modifier = Modifier.height(16.dp))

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
            Spacer(modifier = Modifier.height(16.dp))

            Text("Cuenta de dueño", style = MaterialTheme.typography.bodyMedium)
            Text("Contraseña de 8 a 128 caracteres", style = MaterialTheme.typography.bodySmall)

            Spacer(modifier = Modifier.height(24.dp))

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
                        onRegisterSuccess((uiState as AuthUiState.Success).user.role)
                    }
                }
                else -> {}
            }

            KahuButton(
                text = "Registrarse",
                onClick = { viewModel.register(name, email, password, UserRoles.OWNER) },
                enabled = name.isNotBlank() && email.isNotBlank() && password.length in 8..128 && uiState !is AuthUiState.Loading
            )

            Spacer(modifier = Modifier.height(16.dp))

            TextButton(onClick = onNavigateBack, enabled = uiState !is AuthUiState.Loading) {
                Text(
                    text = "¿Ya tienes cuenta? Inicia sesión",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
