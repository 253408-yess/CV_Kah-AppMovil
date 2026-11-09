package com.yess.cvkahu.ui.vet

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.ui.components.KahuCard
import com.yess.cvkahu.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitasAgendadasVetScreen(
    viewModel: CitasVetViewModel,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda Veterinaria - KAHÚ") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is VetUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                is VetUiState.Error -> {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is VetUiState.Success -> {
                    if (state.appointments.isEmpty()) {
                        Text(
                            text = "No hay citas programadas.",
                            modifier = Modifier.align(Alignment.Center),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.appointments) { appt ->
                                VetAppointmentItemCard(appointment = appt, onStatusChange = { newStatus ->
                                    viewModel.updateAppointmentStatus(appt.id, newStatus)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VetAppointmentItemCard(
    appointment: Appointment,
    onStatusChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    KahuCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Paciente: ${appointment.petName} (${appointment.ownerName})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(status = appointment.status)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Motivo: ${appointment.reason}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Fecha: ${appointment.dateTime}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.wrapContentSize(Alignment.TopStart)) {
                Button(
                    onClick = { expanded = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("Cambiar Estado", color = MaterialTheme.colorScheme.onSecondary)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Esperando") },
                        onClick = { expanded = false; onStatusChange("ESPERANDO") }
                    )
                    DropdownMenuItem(
                        text = { Text("En Atención") },
                        onClick = { expanded = false; onStatusChange("EN_ATENCION") }
                    )
                    DropdownMenuItem(
                        text = { Text("Completada") },
                        onClick = { expanded = false; onStatusChange("COMPLETADA") }
                    )
                }
            }
        }
    }
}
