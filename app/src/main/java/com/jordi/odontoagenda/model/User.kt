package com.jordi.odontoagenda.model
enum class UserRole {
    PACIENTE,
    TRABAJADOR
}
data class User (
    val uid: String = "",
    val nombre: String = "",
    val email: String = "",
    val telefono: String = "",
    val rol: String = UserRole.PACIENTE.name,

    )