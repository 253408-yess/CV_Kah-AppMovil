package com.yess.cvkahu

import com.yess.cvkahu.data.api.AuthInterceptor
import com.yess.cvkahu.data.api.KahuApiService
import com.yess.cvkahu.data.dto.LoginRequestDto
import com.yess.cvkahu.data.dto.RegisterRequestDto
import com.yess.cvkahu.data.repository.AppointmentRepositoryImpl
import com.yess.cvkahu.data.repository.PetRepositoryImpl
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.junit.AfterClass
import org.junit.Assert.*
import org.junit.BeforeClass
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

// Retrofit y Express reales; almacenamiento aislado en memoria, sin tocar los datos locales.
class BackendIntegrationTest {
    private var token: String? = null
    private var requests = 0
    private var lastRequestHadAuthorization = false
    private val client = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor { token })
        .addInterceptor { chain ->
            requests++
            lastRequestHadAuthorization = chain.request().header("Authorization") != null
            chain.proceed(chain.request())
        }.build()
    private val api = Retrofit.Builder().baseUrl(baseUrl).client(client)
        .addConverterFactory(format.asConverterFactory("application/json".toMediaType()))
        .build().create(KahuApiService::class.java)
    private val pets = PetRepositoryImpl(api)
    private val appointments = AppointmentRepositoryImpl(api)

    private suspend fun owner() {
        val email = "android-${UUID.randomUUID()}@example.test"
        val password = UUID.randomUUID().toString()
        token = "previous-session-token"
        val registered = api.register(RegisterRequestDto("Prueba Retrofit", email, password, "DUEÑO"))
        assertFalse(lastRequestHadAuthorization)
        assertEquals("DUEÑO", registered.user.role)
        val login = api.login(LoginRequestDto(email, password))
        assertFalse(lastRequestHadAuthorization)
        token = login.token
    }

    @Test fun realOwnerCrudThroughRetrofitAndRepositories() = runBlocking {
        owner()
        assertTrue(pets.getPets().getOrThrow().isEmpty())
        assertTrue(lastRequestHadAuthorization)
        val pet = pets.createPet("Mascota Retrofit", "Gato", "Mestizo", 2, 4.5).getOrThrow()
        val updated = pets.updatePet(pet.copy(age = 3)).getOrThrow()
        assertEquals(3, updated.age)
        assertTrue(appointments.getAppointments().getOrThrow().isEmpty())
        val appointment = appointments.createAppointment(pet.id, "2030-01-02 16:30", "Consulta Retrofit").getOrThrow()
        assertEquals("Prueba Retrofit", appointment.ownerName)
        val edited = appointments.updateAppointment(appointment.id, pet.id, "2030-01-03 17:00", "Consulta editada").getOrThrow()
        assertEquals("2030-01-03 17:00", edited.dateTime)
        val blockedDelete = pets.deletePet(pet.id)
        assertTrue(blockedDelete.isFailure)
        assertTrue(blockedDelete.exceptionOrNull()!!.message!!.contains("409"))
        assertTrue(blockedDelete.exceptionOrNull()!!.message!!.contains("citas asociadas"))
        appointments.deleteAppointment(appointment.id).getOrThrow()
        assertTrue(appointments.getAppointments().getOrThrow().isEmpty())
        pets.deletePet(pet.id).getOrThrow()
        assertTrue(pets.getPets().getOrThrow().isEmpty())
    }

    @Test fun realVetLoginDeserializesSeedAndUpdatesState() = runBlocking {
        val login = api.login(LoginRequestDto("vet@kahu.gmail.com", "CVKahu1234"))
        token = login.token
        assertEquals("VETERINARIO", login.user.role)
        val realAppointments = appointments.getAppointments().getOrThrow()
        val seed = realAppointments.first { it.id == "c1" }
        assertEquals("p1", seed.petId)
        assertEquals("Alexandros Jose", seed.ownerName)
        assertEquals("2026-11-12 10:00", seed.dateTime)
        assertEquals("En Atención", appointments.updateAppointmentStatus(seed.id, "En Atención").getOrThrow().status)
        assertTrue(pets.getPets().isFailure)
    }

    @Test fun interceptorBlocksProtectedRequestsBeforeSessionAndAfterLogout() = runBlocking {
        assertThrows(IOException::class.java) { runBlocking { api.getPets() } }
        assertEquals(0, requests)
        owner()
        api.getPets()
        val beforeLogout = requests
        token = null
        assertThrows(IOException::class.java) { runBlocking { api.getAppointments() } }
        assertEquals(beforeLogout, requests)
    }

    @Test fun realServerValidationMessageSurvivesRepository() = runBlocking {
        owner()
        val result = pets.createPet("Mascota", "Gato", "Mestizo", -1, 4.5)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("HTTP 400"))
        assertTrue(result.exceptionOrNull()!!.message!!.contains("valores válidos"))
    }

    companion object {
        private val format = Json { ignoreUnknownKeys = true }
        private var process: Process? = null
        private lateinit var baseUrl: String

        @JvmStatic @BeforeClass fun startBackend() {
            val directory = System.getenv("KAHU_BACKEND_PATH")?.let(::File)
                ?: listOf(File("."), File("..")).firstOrNull { File(it, "server.js").isFile }
            require(directory != null && File(directory, "server.js").isFile) {
                "No se encontró el backend del proyecto. Ejecuta npm ci desde la raíz."
            }
            val builder = ProcessBuilder("node", "-e",
                "const app=require(process.env.KAHU_TEST_BACKEND_SERVER);const s=app.listen(0,'127.0.0.1',()=>console.log('KAHU_TEST_PORT:'+s.address().port));")
                .directory(directory.absoluteFile).redirectErrorStream(true)
            builder.environment()["SECRET_KEY"] = Base64.getEncoder().encodeToString(ByteArray(48).also { SecureRandom().nextBytes(it) })
            builder.environment()["KAHU_TEST_BACKEND_SERVER"] = File(directory, "server.js").absolutePath
            builder.environment()["KAHU_DATA_FILE"] = ":memory:"
            builder.environment()["NODE_ENV"] = "test"
            val child = builder.start()
            process = child
            try {
                val line = CompletableFuture.supplyAsync {
                    child.inputStream.bufferedReader().lineSequence().first { it.startsWith("KAHU_TEST_PORT:") }
                }.get(20, TimeUnit.SECONDS)
                baseUrl = "http://127.0.0.1:${line.substringAfter(':')}/"
            } catch (error: Exception) {
                child.destroyForcibly()
                throw IllegalStateException("No se pudo iniciar el backend real para las pruebas.", error)
            }
        }

        @JvmStatic @AfterClass fun stopBackend() {
            process?.let {
                it.destroy()
                if (!it.waitFor(5, TimeUnit.SECONDS)) it.destroyForcibly()
            }
        }
    }
}
