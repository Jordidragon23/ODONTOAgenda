package com.jordi.odontoagenda

import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.Horario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HorarioTest {

    private val lunes = "2030-01-07"
    private val sabado = "2030-01-12"

    @Test
    fun pasarHorasAMinutosYAlReves() {
        assertEquals(570, Horario.aMinutos("09:30"))
        assertEquals("09:30", Horario.aTexto(570))
        assertEquals("10:45", Horario.calcularHoraFin("10:00", 45))
    }

    @Test
    fun citasPegadasNoSeSolapan() {
        assertFalse(Horario.seSolapan(540, 600, 600, 645))
        assertTrue(Horario.seSolapan(570, 630, 600, 645))
    }

    @Test
    fun diaVacioLimpieza45min() {
        val huecos = Horario.calcularHuecosLibres(lunes, 45, emptyList())
        assertEquals("09:00", huecos.first())
        assertTrue(huecos.contains("13:15"))
        assertFalse(huecos.contains("13:30"))
        assertEquals("19:15", huecos.last())
    }

    @Test
    fun unaCitaOcupadaQuitaLosHuecosQueSePisan() {
        val ocupada = Appointment(id = "a", fecha = lunes, horaInicio = "10:00", horaFin = "10:45")
        val huecos = Horario.calcularHuecosLibres(lunes, 60, listOf(ocupada))
        assertTrue(huecos.contains("09:00"))
        assertFalse(huecos.contains("09:15"))
        assertFalse(huecos.contains("10:00"))
        assertTrue(huecos.contains("10:45"))
    }

    @Test
    fun alMoverNoCuentaSuPropioHueco() {
        val miCita = Appointment(id = "mia", fecha = lunes, horaInicio = "10:00", horaFin = "10:45")
        val huecos = Horario.calcularHuecosLibres(lunes, 45, listOf(miCita), citaIgnorada = "mia")
        assertTrue(huecos.contains("10:15"))
    }

    @Test
    fun finDeSemanaCerrado() {
        assertTrue(Horario.calcularHuecosLibres(sabado, 20, emptyList()).isEmpty())
    }

    @Test
    fun regla24Horas() {
        assertTrue(Horario.faltanMasDe24Horas(lunes, "10:00"))
        assertFalse(Horario.faltanMasDe24Horas("2020-01-01", "10:00"))
    }
}