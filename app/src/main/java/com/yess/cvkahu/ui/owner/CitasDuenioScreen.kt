package com.yess.cvkahu.ui.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.domain.model.Appointment
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.model.validateAppointment
import com.yess.cvkahu.ui.components.KahuCard
import com.yess.cvkahu.ui.components.KahuTextField
import com.yess.cvkahu.ui.components.StatusBadge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitasDuenioScreen(viewModel: CitasDuenioViewModel, onBackClick: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val actionMessage by viewModel.actionMessage.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showBookDialog by remember { mutableStateOf(false) }
    var appointmentToEdit by remember { mutableStateOf<Appointment?>(null) }

    LaunchedEffect(Unit) { viewModel.loadData() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Citas - KAHÚ") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.loadData(force = true) }, enabled = !isSaving) {
                        Text("Actualizar", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (!isSaving && uiState is OwnerUiState.Success) showBookDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Text("+") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val state = uiState) {
                OwnerUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                is OwnerUiState.Error -> Column(Modifier.align(Alignment.Center).padding(16.dp)) {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { viewModel.loadData(force = true) }) { Text("Reintentar") }
                }
                is OwnerUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.appointmentsLoading || isSaving) {
                            item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                        }
                        if (state.appointmentsError != null) {
                            item {
                                Column {
                                    Text("No se pudieron cargar las citas: ${state.appointmentsError}",
                                        color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = { viewModel.loadData(force = true) }) { Text("Reintentar citas") }
                                }
                            }
                        } else if (!state.appointmentsLoading && state.appointments.isEmpty()) {
                            item { Text("No tienes citas agendadas.") }
                        }
                        items(state.appointments, key = { it.id }) { appointment ->
                            AppointmentItemCard(
                                appointment = appointment,
                                enabled = !isSaving,
                                onEdit = { appointmentToEdit = appointment },
                                onCancel = { viewModel.cancelAppointment(appointment.id) }
                            )
                        }
                    }
                    if (showBookDialog || appointmentToEdit != null) {
                        BookAppointmentDialog(
                            pets = state.pets,
                            initialAppointment = appointmentToEdit,
                            isSaving = isSaving,
                            saveError = actionMessage,
                            onDismiss = { showBookDialog = false; appointmentToEdit = null },
                            onSave = { petId, dateTime, reason ->
                                val edited = appointmentToEdit
                                val close: () -> Unit = { showBookDialog = false; appointmentToEdit = null }
                                if (edited == null) viewModel.addAppointment(petId, dateTime, reason, close)
                                else viewModel.updateAppointment(edited.id, petId, dateTime, reason, close)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppointmentItemCard(appointment: Appointment, enabled: Boolean, onEdit: () -> Unit, onCancel: () -> Unit) {
    KahuCard {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Mascota: ${appointment.petName}", style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(status = appointment.status)
                if (appointment.status == "Esperando") {
                    IconButton(onClick = onEdit, enabled = enabled) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar cita", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                IconButton(onClick = onCancel, enabled = enabled) {
                    Icon(Icons.Default.Delete, contentDescription = "Cancelar cita", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Motivo: ${appointment.reason}", style = MaterialTheme.typography.bodyMedium)
            Text("Fecha: ${appointment.dateTime}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun BookAppointmentDialog(
    pets: List<Pet>,
    initialAppointment: Appointment? = null,
    isSaving: Boolean = false,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var selectedPetId by remember { mutableStateOf(initialAppointment?.petId ?: pets.firstOrNull()?.id.orEmpty()) }
    var dateTime by remember { mutableStateOf(initialAppointment?.dateTime.orEmpty()) }
    var reason by remember { mutableStateOf(initialAppointment?.reason.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }
    val selectedPet = pets.find { it.id == selectedPetId }
    val error = validateAppointment(selectedPet?.id.orEmpty(), dateTime, reason)

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(if (initialAppointment == null) "Agendar Nueva Cita" else "Editar Cita") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pets.isEmpty()) {
                    Text("Debe registrar al menos una mascota primero.", color = MaterialTheme.colorScheme.error)
                } else {
                    Box {
                        TextButton(onClick = { expanded = true }, enabled = !isSaving) {
                            Text("Mascota: ${selectedPet?.name ?: "Seleccionar"} ▾")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            pets.forEach { pet ->
                                DropdownMenuItem(text = { Text("${pet.name} (${pet.species}, ${pet.breed})") },
                                    onClick = { selectedPetId = pet.id; expanded = false })
                            }
                        }
                    }
                }
                KahuTextField(dateTime, { dateTime = it }, "Fecha y hora (AAAA-MM-DD HH:mm)", enabled = !isSaving)
                KahuTextField(reason, { reason = it }, "Motivo de consulta", enabled = !isSaving)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedPet?.let { onSave(it.id, dateTime.trim(), reason.trim()) } },
                enabled = !isSaving && error == null && selectedPet != null
            ) { Text(if (isSaving) "Guardando…" else if (initialAppointment == null) "Agendar" else "Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancelar") } }
    )
}
