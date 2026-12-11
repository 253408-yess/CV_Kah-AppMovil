package com.yess.cvkahu.domain.model

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

fun validatePet(name: String, species: String, breed: String?, age: Int?, weight: Double?): String? = when {
    name.trim().length !in 1..100 -> "El nombre es obligatorio (máximo 100 caracteres)."
    species.trim().length !in 1..60 -> "La especie es obligatoria (máximo 60 caracteres)."
    breed == null || breed.trim().length !in 1..100 -> "La raza es obligatoria (máximo 100 caracteres)."
    age == null || age !in 0..100 -> "La edad debe ser un número entero de 0 a 100 años."
    weight == null || !weight.isFinite() || weight <= 0 || weight > 1000 -> "El peso debe ser mayor que 0 y máximo 1000 kg."
    else -> null
}

fun validateAppointment(petId: String, dateTime: String, reason: String): String? = when {
    petId.isBlank() -> "Selecciona una mascota."
    runCatching {
        LocalDateTime.parse(dateTime.trim(),
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT))
    }.isFailure -> "Escribe una fecha y hora válidas: AAAA-MM-DD HH:mm."
    reason.trim().length !in 1..500 -> "El motivo es obligatorio (máximo 500 caracteres)."
    else -> null
}
