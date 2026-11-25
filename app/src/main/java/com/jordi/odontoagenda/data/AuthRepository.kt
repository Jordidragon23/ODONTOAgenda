package com.jordi.odontoagenda.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.jordi.odontoagenda.model.User
import com.jordi.odontoagenda.model.UserRole
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val usersCollection = db.collection("users")
    val currentUserId: String?
        get() = auth.currentUser?.uid

    // REGISTRAR USUARIO + GUARDAR SU ROL EN FIRESTORE

    suspend fun registerUser(
        nombre: String,
        email: String,
        pass: String,
        telefono: String,
        rol: UserRole
    ): Result<User> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email, pass).await()
            val uid = authResult.user?.uid ?: throw Exception("Error al generar el UID")
            val newUser = User(
                uid = uid,
                nombre = nombre,
                email = email,
                telefono = telefono,
                rol = rol.name
            )
            usersCollection.document(uid).set(newUser).await()
            authResult.user?.sendEmailVerification()?.await()
            Result.success(newUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // INICIAR SESIÓN Y LEER QUÉ ROL TIENE (PACIENTE O TRABAJADOR)
    suspend fun loginUser(email: String, pass: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, pass).await()
            val uid = authResult.user?.uid ?: throw Exception("Error al generar el UID")
            val snapshot = usersCollection.document(uid).get().await()
            val user = snapshot.toObject(User::class.java)
                ?: throw Exception("El usuario no tiene datos registrados en la clínica.")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // RECUPERAR DATOS DEL USUARIO ACTUAL (para cuando abre la app ya logueado)
    suspend fun getCurrentUserData(): Result<User> {
        val uid = currentUserId ?: return Result.failure(Exception("No hay sesión"))
        return try {
            val snapshot = usersCollection.document(uid).get().await()
            val user = snapshot.toObject(User::class.java)
                ?: throw Exception("No se pudo obtener los datos del usuario")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ¿EL USUARIO CON SESIÓN ABIERTA YA HA VERIFICADO SU CORREO?
    fun correoVerificado(): Boolean {
        return auth.currentUser?.isEmailVerified == true
    }

    // BOTÓN "YA HE VERIFICADO": recargar el usuario desde Firebase para ver si ya pulsó el enlace
    suspend fun comprobarVerificacion(): Result<Boolean> {
        return try {
            auth.currentUser?.reload()?.await()
            Result.success(correoVerificado())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // BOTÓN "REENVIAR CORREO"
    suspend fun reenviarCorreoVerificacion(): Result<Unit> {
        return try {
            auth.currentUser?.sendEmailVerification()?.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // OBTENER LISTA DE ODONTÓLOGOS/TRABAJADORES (para que el paciente elija con quién pedir cita)
    suspend fun getWorkers(): Result<List<User>> {
        return try {
            val snapshot = usersCollection
                .whereEqualTo("rol", UserRole.TRABAJADOR.name)
                .get()
                .await()
            Result.success(snapshot.toObjects(User::class.java))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        auth.signOut()
    }
}