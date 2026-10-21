package com.jordi.odontoagenda.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jordi.odontoagenda.data.AppointmentRepository
import com.jordi.odontoagenda.data.AuthRepository
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.AppointmentStatus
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

    // Usuario logueado actualmente
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    // Lista de odontólogos disponibles
    private val _workers = MutableStateFlow<List<User>>(emptyList())
    val workers: StateFlow<List<User>> = _workers.asStateFlow()

    // Odontólogo y fecha seleccionados en la pantalla
    private val _selectedWorker = MutableStateFlow<User?>(null)
    val selectedWorker: StateFlow<User?> = _selectedWorker.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now().toString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // Citas ocupadas de ese doctor en esa fecha (en tiempo real)
    private val _workerDayAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val workerDayAppointments: StateFlow<List<Appointment>> = _workerDayAppointments.asStateFlow()

    // Citas del propio paciente ("Mis Próximas Visitas" en tiempo real)
    private val _myAppointments = MutableStateFlow<List<Appointment>>(emptyList())
    val myAppointments: StateFlow<List<Appointment>> = _myAppointments.asStateFlow()

    // Mensajes de aviso (Toast) y estado de carga
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Jobs para controlar las escuchas en tiempo real de Firebase
    private var workerScheduleJob: Job? = null
    private var myAppointmentsJob: Job? = null

    val clinicHours = listOf(
        "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
        "12:00", "12:30", "16:00", "16:30", "17:00", "17:30"
    )

    init {
        checkExistingSession()
    }

    private fun checkExistingSession() {
        if (authRepo.currentUserId != null) {
            viewModelScope.launch {
                _isLoading.value = true
                authRepo.getCurrentUserData().onSuccess { user ->
                    onUserAuthenticated(user)
                }.onFailure {
                    authRepo.logout()
                }
                _isLoading.value = false
            }
        }
    }

    fun login(email: String, pass: String) {
        viewModelScope.launch {
            _isLoading.value = true
            authRepo.loginUser(email.trim(), pass).onSuccess { user ->
                onUserAuthenticated(user)
            }.onFailure { e ->
                _statusMessage.value = "Error: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    fun register(nombre: String, email: String, pass: String, telefono: String, rol: UserRole) {
        viewModelScope.launch {
            _isLoading.value = true
            authRepo.registerUser(nombre.trim(), email.trim(), pass, telefono.trim(), rol).onSuccess { user ->
                onUserAuthenticated(user)
            }.onFailure { e ->
                _statusMessage.value = "Error al registrar: ${e.localizedMessage}"
            }
            _isLoading.value = false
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

    fun bookSlot(hora: String) {
        val patient = _currentUser.value ?: return
        val worker = _selectedWorker.value ?: return
        val date = _selectedDate.value

        viewModelScope.launch {
            _isLoading.value = true
            val nuevaCita = Appointment(
                pacienteId = patient.uid,
                pacienteNombre = patient.nombre,
                trabajadorId = worker.uid,
                trabajadorNombre = worker.nombre,
                fecha = date,
                hora = hora,
                motivo = "Revisión general",
                estado = AppointmentStatus.CONFIRMADA.name
            )
            appointmentRepo.bookAppointment(nuevaCita).onSuccess {
                _statusMessage.value = "✅ Cita reservada el $date a las $hora"
            }.onFailure { e ->
                _statusMessage.value = "Error al reservar: ${e.localizedMessage}"
            }
            _isLoading.value = false
        }
    }

    fun cancelAppointment(citaId: String) {
        viewModelScope.launch {
            appointmentRepo.cancelAppointment(citaId).onSuccess {
                _statusMessage.value = "Cita cancelada"
            }.onFailure { e ->
                _statusMessage.value = "Error al cancelar: ${e.localizedMessage}"
            }
        }
    }

    fun logout() {
        workerScheduleJob?.cancel()
        myAppointmentsJob?.cancel()
        authRepo.logout()
        _currentUser.value = null
        _myAppointments.value = emptyList()
        _workerDayAppointments.value = emptyList()
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}