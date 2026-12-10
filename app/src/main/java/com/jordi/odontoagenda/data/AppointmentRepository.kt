package com.jordi.odontoagenda.data

import com.google.firebase.firestore.FirebaseFirestore
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.AppointmentStatus
import com.jordi.odontoagenda.model.Horario
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AppointmentRepository {
    private val db = FirebaseFirestore.getInstance()
    private val citasCollection = db.collection("citas")

    // Comprueba en Firestore que ninguna cita confirmada del doctor se pise con el tramo pedido
    private suspend fun huecoSigueLibre(
        trabajadorId: String,
        fecha: String,
        horaInicio: String,
        horaFin: String,
        citaIgnorada: String?
    ): Boolean {
        val snapshot = citasCollection
            .whereEqualTo("trabajadorId", trabajadorId)
            .whereEqualTo("fecha", fecha)
            .get()
            .await()

        val citas = snapshot.toObjects(Appointment::class.java)
        val inicio = Horario.aMinutos(horaInicio)
        val fin = Horario.aMinutos(horaFin)

        return citas.none { otra ->
            otra.estado == AppointmentStatus.CONFIRMADA.name &&
                    otra.id != citaIgnorada &&
                    otra.horaInicio.isNotBlank() &&
                    Horario.seSolapan(
                        inicio,
                        fin,
                        Horario.aMinutos(otra.horaInicio),
                        Horario.aMinutos(otra.horaFin)
                    )
        }
    }

    suspend fun bookAppointment(cita: Appointment): Result<Unit> {
        return try {
            val libre = huecoSigueLibre(
                cita.trabajadorId,
                cita.fecha,
                cita.horaInicio,
                cita.horaFin,
                null
            )
            if (!libre) {
                throw Exception("Ese hueco acaba de ocuparse, elige otra hora")
            }

            // Usamos ID automático porque las citas tienen duraciones distintas y pueden moverse
            val docRef = citasCollection.document()
            val citaConID = cita.copy(
                id = docRef.id,
                estado = AppointmentStatus.CONFIRMADA.name
            )
            docRef.set(citaConID).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getWorkerAppointmentsByDateRealtime(
        trabajadorId: String,
        fecha: String
    ): Flow<List<Appointment>> = callbackFlow {
        val listener = citasCollection
            .whereEqualTo("trabajadorId", trabajadorId)
            .whereEqualTo("fecha", fecha)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val citas = snapshot?.toObjects(Appointment::class.java)
                    ?.filter { it.estado != AppointmentStatus.CANCELADA.name }
                    ?: emptyList()
                trySend(citas)
            }
        awaitClose { listener.remove() }
    }

    fun getPatientAppointmentsRealtime(patientId: String): Flow<List<Appointment>> = callbackFlow {
        val listener = citasCollection
            .whereEqualTo("pacienteId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val citas = snapshot?.toObjects(Appointment::class.java)
                    ?.filter { it.estado != AppointmentStatus.CANCELADA.name }
                    ?.sortedWith(compareBy({ it.fecha }, { it.horaInicio }))
                    ?: emptyList()
                trySend(citas)
            }
        awaitClose { listener.remove() }
    }

    // Borrado lógico para conservar historial en la base de datos
    suspend fun cancelAppointment(citaID: String): Result<Unit> {
        return try {
            citasCollection.document(citaID)
                .update("estado", AppointmentStatus.CANCELADA.name)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // Reprograma fecha y horas manteniendo el ID y la duración original de la cita
    suspend fun moverCita(
        cita: Appointment,
        nuevaFecha: String,
        nuevaHoraInicio: String
    ): Result<Unit> {
        return try {
            val nuevaHoraFin = Horario.calcularHoraFin(nuevaHoraInicio, cita.duracionMinutos)
            val libre = huecoSigueLibre(
                cita.trabajadorId,
                nuevaFecha,
                nuevaHoraInicio,
                nuevaHoraFin,
                cita.id
            )
            if (!libre) {
                throw Exception("Ese hueco acaba de ocuparse, elige otra hora")
            }

            citasCollection.document(cita.id)
                .update(
                    mapOf(
                        "fecha" to nuevaFecha,
                        "horaInicio" to nuevaHoraInicio,
                        "horaFin" to nuevaHoraFin
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}