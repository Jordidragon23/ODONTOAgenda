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
    val horaInicio: String = "",
    val horaFin: String = "",
    val tipoCita: String = TipoCita.REVISION.name,
    val duracionMinutos: Int = 20,
    val motivo: String = "Revisión general",
    val notasPaciente: String = "",
    val estado: String = AppointmentStatus.CONFIRMADA.name
)