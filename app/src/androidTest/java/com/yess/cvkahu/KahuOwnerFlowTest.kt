package com.yess.cvkahu

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.yess.cvkahu.data.local.AuthPreferences
import java.util.UUID
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// Requires a connected device and the real backend running at BuildConfig.API_BASE_URL.
class KahuOwnerFlowTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun launchLoggedOut() {
        AuthPreferences(InstrumentationRegistry.getInstrumentation().targetContext).clearSession()
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After fun close() {
        scenario?.close()
        AuthPreferences(InstrumentationRegistry.getInstrumentation().targetContext).clearSession()
    }

    private fun waitText(text: String) {
        compose.waitUntil(45000) {
            compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(text).assertExists()
    }

    private fun field(label: String, value: String) {
        compose.onNode(hasSetTextAction() and hasText(label)).performTextReplacement(value)
    }

    private fun addPet(name: String) {
        compose.onNodeWithText("+").performClick()
        field("Nombre", name)
        field("Especie (ej. Perro, Gato)", "Gato")
        field("Raza (ej. Mestizo)", "Mestizo")
        field("Edad (años)", "2")
        field("Peso (kg)", "4.5")
        compose.onNodeWithText("Guardar").performClick()
        waitText(name)
    }

    @Test fun registerLoginPetCrudSelectSecondPetAndAppointmentCrud() {
        val suffix = UUID.randomUUID().toString().take(8)
        val email = "ui-$suffix@example.test"
        val password = UUID.randomUUID().toString()
        val firstPet = "Mascota A $suffix"
        val secondPet = "Mascota B $suffix"

        compose.onNodeWithText("¿No tienes cuenta? Regístrate aquí").performClick()
        field("Nombre Completo", "Prueba de interfaz $suffix")
        field("Correo Electrónico", email)
        field("Contraseña", password)
        compose.onNodeWithText("Registrarse").performClick()
        waitText("Mis Mascotas - KAHÚ")

        addPet(firstPet)
        compose.onNodeWithContentDescription("Editar").performClick()
        field("Edad (años)", "4")
        compose.onNodeWithText("Guardar").performClick()
        waitText("Edad: 4 años | Peso: 4.5 kg")
        addPet(secondPet)

        compose.onNodeWithText("Mis citas").performClick()
        waitText("Mis Citas - KAHÚ")
        compose.onNodeWithText("+").performClick()
        compose.onNodeWithText("Mascota: $firstPet ▾").performClick()
        compose.onNodeWithText("$secondPet (Gato, Mestizo)").performClick()
        field("Fecha y hora (AAAA-MM-DD HH:mm)", "2030-01-02 16:30")
        field("Motivo de consulta", "Consulta de interfaz $suffix")
        compose.onNodeWithText("Agendar").performClick()
        waitText("Mascota: $secondPet")
        compose.onNodeWithContentDescription("Editar cita").performClick()
        field("Fecha y hora (AAAA-MM-DD HH:mm)", "2030-01-03 17:00")
        field("Motivo de consulta", "Consulta editada $suffix")
        compose.onNodeWithText("Guardar").performClick()
        waitText("Motivo: Consulta editada $suffix")
        compose.onNodeWithContentDescription("Cancelar cita").performClick()
        waitText("No tienes citas agendadas.")

        compose.onNodeWithContentDescription("Regresar").performClick()
        waitText(firstPet)
        // Delete both own pets after cancelling the associated appointment.
        compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Eliminar"))[0].performClick()
        compose.waitUntil(45000) {
            compose.onAllNodes(androidx.compose.ui.test.hasContentDescription("Eliminar")).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithContentDescription("Eliminar").performClick()
        waitText("No tienes mascotas registradas.")

        compose.onNodeWithContentDescription("Cerrar Sesión").performClick()
        waitText("Iniciar Sesión")
        field("Correo Electrónico", email)
        field("Contraseña", password)
        compose.onNodeWithText("Iniciar Sesión").performClick()
        waitText("Mis Mascotas - KAHÚ")
        compose.onNodeWithContentDescription("Cerrar Sesión").performClick()
        waitText("Iniciar Sesión")
    }
}
