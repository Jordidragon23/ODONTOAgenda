package com.jordi.odontoagenda.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.User
import com.jordi.odontoagenda.model.UserRole
import java.time.LocalDate

@Composable
fun OdontoAgendaApp(viewModel: ClinicViewModel = viewModel()) {
    val currentUser by viewModel.currentUser.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            currentUser == null -> {
                AuthScreen(viewModel = viewModel)
            }
            currentUser?.rol == UserRole.PACIENTE.name -> {
                PatientScreen(user = currentUser!!, viewModel = viewModel)
            }
            else -> {
                WorkerScreen(user = currentUser!!, viewModel = viewModel)
            }
        }

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
fun AuthScreen(viewModel: ClinicViewModel) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var nombre by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.PACIENTE) }
    var adminCode by remember { mutableStateOf("") }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "🦷 OdontoAgenda",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00796B)
        )
        Text(
            text = if (isRegisterMode) "Crear nueva cuenta" else "Acceso a la clínica",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (isRegisterMode) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre completo") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = telefono,
                onValueChange = { telefono = it },
                label = { Text("Teléfono") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Correo electrónico") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("Contraseña (mín. 6 caracteres)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegisterMode) {
            Spacer(modifier = Modifier.height(12.dp))
            Text("Selecciona tu perfil:", fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = selectedRole == UserRole.PACIENTE,
                    onClick = { selectedRole = UserRole.PACIENTE }
                )
                Text("Paciente", modifier = Modifier.padding(end = 16.dp))

                RadioButton(
                    selected = selectedRole == UserRole.TRABAJADOR,
                    onClick = { selectedRole = UserRole.TRABAJADOR }
                )
                Text("Odontólogo / Staff")
            }

            if (selectedRole == UserRole.TRABAJADOR) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = adminCode,
                    onValueChange = { adminCode = it },
                    label = { Text("Código secreto de la clínica") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (isRegisterMode) {
                    if (selectedRole == UserRole.TRABAJADOR && adminCode != "CLINICA2026*") {
                        Toast.makeText(context, "Código de clínica incorrecto", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    viewModel.register(nombre, email, pass, telefono, selectedRole)
                } else {
                    viewModel.login(email, pass)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B))
        ) {
            Text(if (isRegisterMode) "Registrarse" else "Iniciar Sesión")
        }

        TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
            Text(
                if (isRegisterMode) "¿Ya tienes cuenta? Inicia sesión"
                else "¿No tienes cuenta? Regístrate aquí"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientScreen(user: User, viewModel: ClinicViewModel) {
    val workers by viewModel.workers.collectAsState()
    val selectedWorker by viewModel.selectedWorker.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val occupiedAppointments by viewModel.workerDayAppointments.collectAsState()
    val myAppointments by viewModel.myAppointments.collectAsState()

    val next7Days = remember {
        (0..6).map { LocalDate.now().plusDays(it.toLong()).toString() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hola, ${user.nombre}") },
                actions = {
                    TextButton(onClick = { viewModel.logout() }) {
                        Text("Salir", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("1. Selecciona Especialista:", fontWeight = FontWeight.Bold)
                if (workers.isEmpty()) {
                    Text(
                        "Aún no hay odontólogos registrados. Crea una cuenta con rol 'Odontólogo' primero.",
                        color = Color.Gray
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(workers) { worker ->
                            FilterChip(
                                selected = selectedWorker?.uid == worker.uid,
                                onClick = { viewModel.selectWorker(worker) },
                                label = { Text("Dr/a. ${worker.nombre}") }
                            )
                        }
                    }
                }
            }

            item {
                Text("2. Selecciona Fecha:", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(next7Days) { date ->
                        FilterChip(
                            selected = selectedDate == date,
                            onClick = { viewModel.selectDate(date) },
                            label = { Text(date.substring(5)) }
                        )
                    }
                }
            }

            item {
                Text("3. Franjas Horarias Disponibles (En vivo):", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                val occupiedHours = occupiedAppointments.map { it.hora }.toSet()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(viewModel.clinicHours) { hora ->
                        val isOccupied = occupiedHours.contains(hora)
                        Button(
                            onClick = { viewModel.bookSlot(hora) },
                            enabled = !isOccupied && selectedWorker != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00796B),
                                disabledContainerColor = Color(0xFFE0E0E0)
                            )
                        ) {
                            Text(if (isOccupied) "Ocupado" else hora, fontSize = 13.sp)
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Mis Próximas Visitas:", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            if (myAppointments.isEmpty()) {
                item {
                    Text("No tienes visitas programadas actualmente.", color = Color.Gray)
                }
            } else {
                items(myAppointments) { cita ->
                    AppointmentCard(
                        cita = cita,
                        subtitle = "Dr/a. ${cita.trabajadorNombre}",
                        onCancel = { viewModel.cancelAppointment(cita.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerScreen(user: User, viewModel: ClinicViewModel) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dayAppointments by viewModel.workerDayAppointments.collectAsState()

    val next7Days = remember {
        (0..6).map { LocalDate.now().plusDays(it.toLong()).toString() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda: Dr/a. ${user.nombre}") },
                actions = {
                    TextButton(onClick = { viewModel.logout() }) {
                        Text("Salir", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text("Día de consulta:", fontWeight = FontWeight.Bold)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                items(next7Days) { date ->
                    FilterChip(
                        selected = selectedDate == date,
                        onClick = { viewModel.selectDate(date) },
                        label = { Text(date) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Citas reservadas en este día (${dayAppointments.size}):", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (dayAppointments.isEmpty()) {
                Text("No hay pacientes citados para este día.", color = Color.Gray)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dayAppointments.sortedBy { it.hora }) { cita ->
                        AppointmentCard(
                            cita = cita,
                            subtitle = "Paciente: ${cita.pacienteNombre}",
                            onCancel = { viewModel.cancelAppointment(cita.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppointmentCard(cita: Appointment, subtitle: String, onCancel: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "📅 ${cita.fecha}  ⏰ ${cita.hora}", fontWeight = FontWeight.Bold)
                Text(text = subtitle)
                Text(text = cita.motivo, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Cancelar")
            }
        }
    }
}