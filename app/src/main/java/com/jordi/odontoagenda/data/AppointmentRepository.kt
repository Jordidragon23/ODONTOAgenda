package com.jordi.odontoagenda.data

import com.google.firebase.firestore.FirebaseFirestore
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.AppointmentStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AppointmentRepository {
    private val db = FirebaseFirestore.getInstance()
    private val citasCollection = db.collection("citas")

    suspend fun bookAppointment(cita: Appointment): Result<Unit> {
        return try {
            val customDocID = "${cita.trabajadorId}_${cita.fecha}_${cita.hora}"
            val docRef = citasCollection.document(customDocID)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (snapshot.exists()) {
                    val estadoActual: String? = snapshot.getString("estado")
                    if (estadoActual != AppointmentStatus.CANCELADA.name) {
                        throw Exception("Ya existe una cita con estos datos")
                    }
                }

                val citaConID =
                    cita.copy(id = customDocID, estado = AppointmentStatus.CONFIRMADA.name)
                transaction.set(docRef, citaConID)
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ESCUCHAR EN TIEMPO REAL LAS CITAS DE UN DENTISTA EN UN DÍA CONCRETO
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

    // ESCUCHAR EN TIEMPO REAL LAS CITAS DE UN PACIENTE ("Mis Citas")
    fun getPatientAppointmentsRealtime(patientId: String): Flow<List<Appointment>> = callbackFlow {
        val listener = citasCollection
            .whereEqualTo("patientId", patientId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val citas = snapshot?.toObjects(Appointment::class.java)
                    ?.filter { it.estado != AppointmentStatus.CANCELADA.name }
                    ?.sortedWith(compareBy({ it.fecha }, { it.hora }))
                    ?: emptyList()
                trySend(citas)
            }
        awaitClose { listener.remove() }
    }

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
}