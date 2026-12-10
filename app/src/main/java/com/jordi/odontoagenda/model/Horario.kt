package com.jordi.odontoagenda.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object Horario {

    // Turnos de apertura y cierre en minutos desde medianoche (09:00-14:00 y 16:00-20:00)
    private val turnos = listOf(
        9 * 60 to 14 * 60,
        16 * 60 to 20 * 60
    )

    // Cada cuántos minutos se ofrece una hora de inicio
    private const val SALTO = 15

    fun aMinutos(hora: String): Int {
        val partes = hora.split(":")
        return partes[0].toInt() * 60 + partes[1].toInt()
    }

    fun aTexto(minutos: Int): String {
        val horas = minutos / 60
        val mins = minutos % 60
        return "%02d:%02d".format(horas, mins)
    }

    fun calcularHoraFin(horaInicio: String, duracion: Int): String {
        return aTexto(aMinutos(horaInicio) + duracion)
    }

    // Se pisan si una empieza antes de que acabe la otra.
    // Con "<" las citas pegadas (una acaba a las 10:00 y otra empieza a las 10:00) no cuentan como solapadas
    fun seSolapan(inicioA: Int, finA: Int, inicioB: Int, finB: Int): Boolean {
        return inicioA < finB && finA > inicioB
    }

    // Horas de inicio posibles (cada 15 min) para una cita de "duracion" minutos.
    // Descarta días pasados, fines de semana, horas ya pasadas de hoy y huecos que pisan otra cita
    fun calcularHuecosLibres(
        fecha: String,
        duracion: Int,
        citasDelDia: List<Appointment>,
        citaIgnorada: String? = null
    ): List<String> {
        val dia = LocalDate.parse(fecha)
        val hoy = LocalDate.now()

        if (dia.isBefore(hoy)) return emptyList()
        if (dia.dayOfWeek == DayOfWeek.SATURDAY || dia.dayOfWeek == DayOfWeek.SUNDAY) return emptyList()

        val ahora = LocalTime.now().hour * 60 + LocalTime.now().minute
        val ocupadas = citasDelDia.filter {
            it.estado == AppointmentStatus.CONFIRMADA.name &&
                    it.id != citaIgnorada &&
                    it.horaInicio.isNotBlank()
        }

        val huecos = mutableListOf<String>()
        for ((apertura, cierre) in turnos) {
            var inicio = apertura
            while (inicio + duracion <= cierre) {
                val fin = inicio + duracion
                val yaHaPasado = dia == hoy && inicio <= ahora
                val ocupado = ocupadas.any { cita ->
                    seSolapan(inicio, fin, aMinutos(cita.horaInicio), aMinutos(cita.horaFin))
                }
                if (!yaHaPasado && !ocupado) {
                    huecos.add(aTexto(inicio))
                }
                inicio += SALTO
            }
        }
        return huecos
    }

    // Margen mínimo de 24 horas para que el paciente pueda mover o anular su cita
    fun faltanMasDe24Horas(fecha: String, hora: String): Boolean {
        if (hora.isBlank()) return false
        val momentoCita = LocalDateTime.of(LocalDate.parse(fecha), LocalTime.parse(hora))
        return LocalDateTime.now().plusHours(24).isBefore(momentoCita)
    }
}