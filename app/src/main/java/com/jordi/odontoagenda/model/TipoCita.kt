package com.jordi.odontoagenda.model

// Tipos de cita de la clínica y lo que dura cada uno (en minutos)
enum class TipoCita(val titulo: String, val duracionMinutos: Int) {
    REVISION("Revisión general", 20),
    URGENCIA("Urgencia", 30),
    LIMPIEZA("Limpieza bucal", 45),
    EMPASTE("Tratamiento / Empaste", 60)
}