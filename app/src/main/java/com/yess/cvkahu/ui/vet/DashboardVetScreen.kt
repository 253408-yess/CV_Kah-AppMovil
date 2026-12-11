package com.yess.cvkahu.ui.vet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.ui.components.KahuButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardVetScreen(
    onNavigateToAppointments: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler {
        onLogout()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel Veterinario - KAHÚ") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Bienvenido, Doctor(a)",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(32.dp))

            KahuButton(
                text = "Ver Citas Agendadas",
                onClick = onNavigateToAppointments
            )

            Spacer(modifier = Modifier.height(16.dp))

            KahuButton(
                text = "Cerrar Sesión",
                onClick = onLogout,
                isSecondary = true
            )
        }
    }
}
