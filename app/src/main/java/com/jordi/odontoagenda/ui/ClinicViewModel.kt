package com.jordi.odontoagenda.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jordi.odontoagenda.data.AppointmentRepository
import com.jordi.odontoagenda.data.AuthRepository
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.AppointmentStatus
import com.jordi.odontoagenda.model.Horario
import com.jordi.odontoagenda.model.TipoCita
import com.jordi.odontoagenda.model.User
import com.jordi.odontoagenda.model.UserRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class ClinicViewModel : ViewModel() {
    private val authRepo = AuthRepository()
    private val appointmentRepo = AppointmentRepository()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Usuario autenticado pendiente de verificar su correo antes de entrar a la app
    private val _usuarioSinVerificar = MutableStateFlow<User?>(null)
    val usuarioSinVerificar: StateFlow<User?> = _usuarioSinVerificar.asStateFlow()

    private val _workers = MutableStateFlow<List<User>>(emptyList())
    val workers: StateFlow<List<User>> = _workers.asStateFlow()

    private val _selectedWorker = MutableStateFlow<User?>(null)
    val selectedWorker: StateFlow<User?> = _selectedWorker.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now().toString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _tipoSeleccionado = MutableStateFlow(TipoCita.REVISION)
    val tipoSeleccionado: StateFlow<TipoCita> = _tipoSeleccionado.asStateFlow()

    // Cita seleccionada para reprogramar (null cuando no hay ninguna en edición)
    private val _citaAMover = MutableStateFlow<Appointment?>(null)
    val citaAMover: StateFlow<Appointment?> = _citaAMover.asStateFlow()

    private val _workerDayAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val workerDayAppointments: StateFlow<List<Appointment>> = _workerDayAppointments.asStateFlow()

    private val _myAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val myAppointments: StateFlow<List<Appointment>> = _myAppointments.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var workerScheduleJob: Job? = null
    private var myAppointmentsJob: Job? = null

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        if (authRepo.currentUserId != null) {
            viewModelScope.launch {
                _isLoading.value = true
                authRepo.getCurrentUserData().onSuccess { user ->
                    entrarOVerificar(user)
                }.onFailure {
                    authRepo.logout()
                }
                _isLoading.value = false
            }
        }
    }

    fun login(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _statusMessage.value = "Escribe el correo y la contraseña"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            authRepo.loginUser(email.trim(), pass).onSuccess { user ->
                entrarOVerificar(user)
            }.onFailure { e ->
                _statusMessage.value = "Error: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    fun register(nombre: String, email: String, pass: String, telefono: String, rol: UserRole) {
        if (nombre.isBlank() || email.isBlank() || pass.isBlank() || telefono.isBlank()) {
            _statusMessage.value = "Rellena todos los campos"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            authRepo.registerUser(nombre.trim(), email.trim(), pass, telefono.trim(), rol).onSuccess { user ->
                _usuarioSinVerificar.value = user
                _statusMessage.value = "Te hemos enviado un correo de verificación"
            }.onFailure { e ->
                _statusMessage.value = "Error al registrar: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    // Filtra el acceso según si el usuario ya confirmó su enlace de correo
    private suspend fun entrarOVerificar(user: User) {
        if (authRepo.correoVerificado()) {
            onUserAuthenticated(user)
        } else {
            _usuarioSinVerificar.value = user
        }
    }

    fun comprobarVerificacion() {
        viewModelScope.launch {
            _isLoading.value = true
            authRepo.comprobarVerificacion().onSuccess { verificado ->
                if (verificado) {
                    val user = _usuarioSinVerificar.value
                    _usuarioSinVerificar.value = null
                    if (user != null) onUserAuthenticated(user)
                } else {
                    _statusMessage.value = "Todavía no has verificado el correo (mira también en spam)"
                }
            }.onFailure { e ->
                _statusMessage.value = "Error: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    fun reenviarCorreo() {
        viewModelScope.launch {
            authRepo.reenviarCorreoVerificacion().onSuccess {
                _statusMessage.value = "Correo reenviado"
            }.onFailure { e ->
                _statusMessage.value = "Error al reenviar: ${e.localizedMessage}"
            }
        }
    }

    private suspend fun onUserAuthenticated(user: User) {
        _currentUser.value = user
        if (user.rol == UserRole.PACIENTE.name) {
            val list = authRepo.getWorkers().getOrDefault(emptyList())
            _workers.value = list
            if (list.isNotEmpty()) {
                selectWorker(list.first())
            }
            listenToMyPatientAppointments(user.uid)
        } else {
            selectWorker(user)
        }
    }

    fun selectWorker(worker: User) {
        _selectedWorker.value = worker
        listenToWorkerSchedule(worker.uid, _selectedDate.value)
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        _selectedWorker.value?.let { worker ->
            listenToWorkerSchedule(worker.uid, date)
        }
    }

    fun selectTipo(tipo: TipoCita) {
        _tipoSeleccionado.value = tipo
    }

    private fun listenToWorkerSchedule(workerId: String, date: String) {
        workerScheduleJob?.cancel()
        workerScheduleJob = viewModelScope.launch {
            appointmentRepo.getWorkerAppointmentsByDateRealtime(workerId, date).collect { list ->
                _workerDayAppointments.value = list
            }
        }
    }

    private fun listenToMyPatientAppointments(patientId: String) {
        myAppointmentsJob?.cancel()
        myAppointmentsJob = viewModelScope.launch {
            appointmentRepo.getPatientAppointmentsRealtime(patientId).collect { list ->
                _myAppointments.value = list
            }
        }
    }

    fun bookSlot(horaInicio: String, notas: String) {
        val patient = _currentUser.value ?: return
        val worker = _selectedWorker.value ?: return
        val date = _selectedDate.value
        val tipo = _tipoSeleccionado.value
        val horaFin = Horario.calcularHoraFin(horaInicio, tipo.duracionMinutos)

        viewModelScope.launch {
            _isLoading.value = true
            val nuevaCita = Appointment(
                pacienteId = patient.uid,
                pacienteNombre = patient.nombre,
                trabajadorId = worker.uid,
                trabajadorNombre = worker.nombre,
                fecha = date,
                horaInicio = horaInicio,
                horaFin = horaFin,
                tipoCita = tipo.name,
                duracionMinutos = tipo.duracionMinutos,
                motivo = tipo.titulo,
                notasPaciente = notas.trim(),
                estado = AppointmentStatus.CONFIRMADA.name
            )
            appointmentRepo.bookAppointment(nuevaCita).onSuccess {
                _statusMessage.value = "Cita reservada el $date de $horaInicio a $horaFin"
            }.onFailure { e ->
                _statusMessage.value = "Error al reservar: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    // Los odontólogos pueden anular en cualquier momento; los pacientes solo con más de 24 h de margen
    fun puedeModificar(cita: Appointment): Boolean {
        if (currentUser.value?.rol == UserRole.TRABAJADOR.name) return true
        return Horario.faltanMasDe24Horas(cita.fecha, cita.horaInicio)
    }

    fun cancelAppointment(cita: Appointment) {
        if (!puedeModificar(cita)) {
            _statusMessage.value = "Faltan menos de 24 h. Llama a la clínica para cancelarla."
            return
        }
        viewModelScope.launch {
            appointmentRepo.cancelAppointment(cita.id).onSuccess {
                _statusMessage.value = "Cita cancelada"
            }.onFailure { e ->
                _statusMessage.value = "Error al cancelar: ${e.localizedMessage}"
            }
        }
    }

    fun empezarMover(cita: Appointment) {
        if (!puedeModificar(cita)) {
            _statusMessage.value = "Faltan menos de 24 h. Llama a la clínica para cambiarla."
            return
        }
        _citaAMover.value = cita
        val doctor = _workers.value.find { it.uid == cita.trabajadorId }
        if (doctor != null) {
            _selectedWorker.value = doctor
        }
        selectDate(cita.fecha)
    }

    fun cancelarMover() {
        _citaAMover.value = null
    }

    fun confirmarMover(nuevaHora: String) {
        val cita = _citaAMover.value ?: return
        val nuevaFecha = selectedDate.value

        viewModelScope.launch {
            _isLoading.value = true
            appointmentRepo.moverCita(cita, nuevaFecha, nuevaHora).onSuccess {
                _citaAMover.value = null
                _statusMessage.value = "Cita movida al $nuevaFecha a las $nuevaHora"
            }.onFailure { e ->
                _statusMessage.value = "Error al mover: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    fun logout() {
        workerScheduleJob?.cancel()
        myAppointmentsJob?.cancel()
        authRepo.logout()
        _currentUser.value = null
        _usuarioSinVerificar.value = null
        _citaAMover.value = null
        _myAppointments.value = emptyList()
        _workerDayAppointments.value = emptyList()
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}