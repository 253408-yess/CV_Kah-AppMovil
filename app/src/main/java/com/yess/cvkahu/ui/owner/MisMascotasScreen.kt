package com.yess.cvkahu.ui.owner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yess.cvkahu.domain.model.Pet
import com.yess.cvkahu.domain.model.validatePet
import com.yess.cvkahu.ui.components.KahuCard
import com.yess.cvkahu.ui.components.KahuTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisMascotasScreen(
    viewModel: CitasDuenioViewModel,
    onNavigateToAppointments: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler {
        onLogout()
    }

    LaunchedEffect(Unit) {
        viewModel.loadData()
    }

    val uiState by viewModel.uiState.collectAsState()
    val actionMessage by viewModel.actionMessage.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var petToEdit by remember { mutableStateOf<Pet?>(null) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis Mascotas - KAHÚ") },
                actions = {
                    TextButton(onClick = onNavigateToAppointments) {
                        Text("Mis citas", color = MaterialTheme.colorScheme.onPrimary)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar Sesión",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { if (!isSaving) showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text("+")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is OwnerUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                is OwnerUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.loadData(force = true) }) {
                            Text("Reintentar")
                        }
                    }
                }
                is OwnerUiState.Success -> {
                    Column(Modifier.fillMaxSize()) {
                        if (state.appointmentsError != null) {
                            Text("No se pudieron cargar las citas: ${state.appointmentsError}",
                                color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                            TextButton(onClick = { viewModel.loadData(force = true) }) { Text("Reintentar citas") }
                        }
                        if (isSaving) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (state.pets.isEmpty()) {
                            Text(
                                text = "No tienes mascotas registradas.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.pets, key = { it.id }) { pet ->
                                    KahuPetCard(
                                        pet = pet,
                                        onEdit = { if (!isSaving) petToEdit = pet },
                                        onDelete = { if (!isSaving) viewModel.deletePet(pet.id) },
                                        enabled = !isSaving
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Diálogo para Agregar Mascota
        if (showAddDialog) {
            PetFormDialog(
                title = "Registrar Nueva Mascota",
                initialPet = null,
                isSaving = isSaving,
                saveError = actionMessage,
                onDismiss = { showAddDialog = false },
                onSave = { name, species, breed, age, weight ->
                    viewModel.addPet(name, species, breed, age, weight) { showAddDialog = false }
                }
            )
        }

        // Diálogo para Editar Mascota
        petToEdit?.let { pet ->
            PetFormDialog(
                title = "Editar Mascota",
                initialPet = pet,
                isSaving = isSaving,
                saveError = actionMessage,
                onDismiss = { petToEdit = null },
                onSave = { name, species, breed, age, weight ->
                    viewModel.updatePet(pet.copy(name = name, species = species, breed = breed, age = age, weight = weight)) { petToEdit = null }
                }
            )
        }
    }
}

@Composable
fun KahuPetCard(
    pet: Pet,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    enabled: Boolean = true
) {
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
                    text = pet.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row {
                    IconButton(onClick = onEdit, enabled = enabled) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDelete, enabled = enabled) {
                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Especie: ${pet.species} - ${pet.breed}",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Edad: ${pet.age} años | Peso: ${pet.weight} kg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
fun PetFormDialog(
    title: String,
    initialPet: Pet?,
    isSaving: Boolean = false,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Double) -> Unit
) {
    var name by remember { mutableStateOf(initialPet?.name ?: "") }
    var species by remember { mutableStateOf(initialPet?.species ?: "") }
    var breed by remember { mutableStateOf(initialPet?.breed ?: "") }
    var ageStr by remember { mutableStateOf(initialPet?.age?.toString() ?: "") }
    var weightStr by remember { mutableStateOf(initialPet?.weight?.toString() ?: "") }
    val age = ageStr.toIntOrNull()
    val weight = weightStr.replace(',', '.').toDoubleOrNull()
    val validationError = validatePet(name, species, breed, age, weight)

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KahuTextField(value = name, onValueChange = { name = it }, label = "Nombre", enabled = !isSaving)
                KahuTextField(value = species, onValueChange = { species = it }, label = "Especie (ej. Perro, Gato)", enabled = !isSaving)
                KahuTextField(value = breed, onValueChange = { breed = it }, label = "Raza (ej. Mestizo)", enabled = !isSaving)
                KahuTextField(
                    value = ageStr,
                    onValueChange = { ageStr = it },
                    label = "Edad (años)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    enabled = !isSaving
                )
                KahuTextField(
                    value = weightStr,
                    onValueChange = { weightStr = it },
                    label = "Peso (kg)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    enabled = !isSaving
                )
                validationError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (validationError == null && age != null && weight != null) {
                        onSave(name.trim(), species.trim(), breed.trim(), age, weight)
                    }
                },
                enabled = !isSaving && validationError == null,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(if (isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar")
            }
        }
    )
}
