package com.yess.cvkahu

import com.yess.cvkahu.data.dto.AppointmentDto
import com.yess.cvkahu.data.dto.AppointmentWriteDto
import com.yess.cvkahu.data.dto.PetWriteDto
import com.yess.cvkahu.data.local.isTokenCurrent
import com.yess.cvkahu.data.mapper.toDomain
import com.yess.cvkahu.domain.model.validateAppointment
import com.yess.cvkahu.domain.model.validatePet
import com.yess.cvkahu.ui.navigation.homeRouteForRole
import java.util.Base64
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

class ContractTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun realAppointments() = requireNotNull(javaClass.getResource("/appointments-real.json")).readText()

    @Test fun realExpressResponseDeserializesWithoutInventingFields() {
        val appointments = json.decodeFromString<List<AppointmentDto>>(realAppointments())
        assertEquals(2, appointments.size)
        val appointment = appointments.first().toDomain()
        assertEquals("p1", appointment.petId)
        assertEquals("Alexandros Jose", appointment.ownerName)
        assertEquals("2026-11-12 10:00", appointment.dateTime)
        assertEquals("Esperando", appointment.status)
        assertEquals(450.0, appointment.costEstimate, 0.0)
        assertEquals("2026-11-15 16:30", appointments[1].dateTime)
    }

    @Test fun missingRequiredAppointmentFieldsAreRejected() {
        val appointment = json.parseToJsonElement(realAppointments()).jsonArray.first().jsonObject
        for (field in listOf("petId", "ownerName", "dateTime", "id", "ownerId", "status")) {
            val incomplete = JsonObject(appointment.filterKeys { it != field })
            assertThrows(SerializationException::class.java) {
                json.decodeFromString<AppointmentDto>(incomplete.toString())
            }
        }
    }

    @Test fun writesContainOnlyEditableFields() {
        val pet = json.parseToJsonElement(json.encodeToString(PetWriteDto("Kira", "Gato", "Calico", 2, 6.5))).jsonObject
        assertEquals(setOf("name", "species", "breed", "age", "weight"), pet.keys)
        val appointment = json.parseToJsonElement(json.encodeToString(
            AppointmentWriteDto("p2", "2030-01-02 10:00", "Consulta"))).jsonObject
        assertEquals(setOf("petId", "dateTime", "reason"), appointment.keys)
    }

    @Test fun exactBackendRolesHaveDistinctDestinations() {
        assertEquals("owner", homeRouteForRole("DUEÑO"))
        assertEquals("vet", homeRouteForRole("VETERINARIO"))
        assertNull(homeRouteForRole("VET"))
        assertNull(homeRouteForRole("OWNER"))
        assertNull(homeRouteForRole(null))
    }

    @Test fun petValidationRejectsInvalidNumbersAndMissingFields() {
        assertNull(validatePet("Kira", "Gato", "Calico", 2, 6.5))
        assertNotNull(validatePet("Kira", "Gato", "Calico", -1, 6.5))
        assertNotNull(validatePet("Kira", "Gato", "Calico", null, 6.5))
        for (weight in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, 1001.0)) {
            assertNotNull(validatePet("Kira", "Gato", "Calico", 2, weight))
        }
        assertNotNull(validatePet("Kira", "Gato", "", 2, 6.5))
    }

    @Test fun appointmentValidationChecksCalendarTimeAndReason() {
        assertNull(validateAppointment("p2", "2030-01-02 16:30", "Consulta"))
        assertNotNull(validateAppointment("p2", "2030-02-30 16:30", "Consulta"))
        assertNotNull(validateAppointment("p2", "2030-01-02 25:00", "Consulta"))
        assertNotNull(validateAppointment("", "2030-01-02 16:30", "Consulta"))
        assertNotNull(validateAppointment("p2", "2030-01-02 16:30", " "))
    }

    @Test fun expiredOrMalformedJwtIsNotRestored() {
        fun token(expiration: Long): String {
            val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"exp":$expiration}""".toByteArray())
            return "header.$payload.signature"
        }
        assertTrue(isTokenCurrent(token(200), 100))
        assertFalse(isTokenCurrent(token(100), 100))
        assertFalse(isTokenCurrent(token(99), 100))
        assertFalse(isTokenCurrent("invalid", 100))
    }
}
