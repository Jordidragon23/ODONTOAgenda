package com.jordi.odontoagenda.model
enum class AppointmentStatus {
    CONFIRMADA,
    CANCELADA,
    BLOQUEADA
}
data class Appointment(
    val id: String = "",
    val pacienteId: String = "",
    val pacienteNombre: String = "",
    val trabajadorId: String = "",
    val trabajadorNombre: String = "",
    val fecha: String = "",
    val hora: String = "",
    val motivo: String = "Revisión general",
    val estado: String = AppointmentStatus.CONFIRMADA.name
)