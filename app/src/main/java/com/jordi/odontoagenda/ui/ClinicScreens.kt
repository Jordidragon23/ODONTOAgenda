package com.jordi.odontoagenda.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jordi.odontoagenda.R
import com.jordi.odontoagenda.model.Appointment
import com.jordi.odontoagenda.model.AppointmentStatus
import com.jordi.odontoagenda.model.Horario
import com.jordi.odontoagenda.model.TipoCita
import com.jordi.odontoagenda.model.User
import com.jordi.odontoagenda.model.UserRole
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

// Paleta de colores extraída del logo
val ColorPrincipal = Color(0xFF3F7F8C)
val ColorTarjeta = Color(0xFFDCEEF1)
val ColorResumen = Color(0xFFB9DCE2)
val ColorNota = Color(0xFFFFE0B2)
val ColorTextoNota = Color(0xFFE65100)

@Composable
fun Logo() {
    Image(
        painter = painterResource(id = R.drawable.logo_odontoagenda),
        contentDescription = "Logo de OdontoAgenda",
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
    )
}

@Composable
fun TextoAyuda(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodySmall,
        color = Color.Gray,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun TituloPaso(texto: String) {
    Text(
        text = texto,
        fontWeight = FontWeight.Bold,
        textDecoration = TextDecoration.Underline
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarraSuperior(titulo: String, onSalir: () -> Unit) {
    TopAppBar(
        title = { Text(titulo) },
        actions = {
            TextButton(onClick = onSalir) {
                Text("Salir", color = Color.White)
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ColorPrincipal,
            titleContentColor = Color.White
        )
    )
}

@Composable
fun OdontoAgendaApp(viewModel: ClinicViewModel = viewModel()) {
    val currentUser by viewModel.currentUser.collectAsState()
    val usuarioSinVerificar by viewModel.usuarioSinVerificar.collectAsState()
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
            usuarioSinVerificar != null -> {
                VerifyEmailScreen(
                    email = usuarioSinVerificar!!.email,
                    viewModel = viewModel
                )
            }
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
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Logo()

        Text(
            text = if (isRegisterMode) "Crear cuenta" else "Acceso a la clínica",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            RadioButton(
                selected = !isRegisterMode,
                onClick = { isRegisterMode = false }
            )
            Text("Iniciar sesión", modifier = Modifier.padding(end = 16.dp))

            RadioButton(
                selected = isRegisterMode,
                onClick = { isRegisterMode = true }
            )
            Text("Registrarse")
        }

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
            label = { Text("Contraseña") },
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
                Text("Odontólogo")
            }

            if (selectedRole == UserRole.TRABAJADOR) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = adminCode,
                    onValueChange = { adminCode = it },
                    label = { Text("Código de la clínica") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isRegisterMode) {
            TextoAyuda("Si no recuerdas tu contraseña, llama a la clínica.")
            Spacer(modifier = Modifier.height(12.dp))
        }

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
            colors = ButtonDefaults.buttonColors(containerColor = ColorPrincipal)
        ) {
            Text(if (isRegisterMode) "Registrarse" else "Entrar")
        }

        if (isRegisterMode) {
            Spacer(modifier = Modifier.height(12.dp))
            TextoAyuda("La contraseña debe tener al menos 6 caracteres.")
        }
    }
}

@Composable
fun VerifyEmailScreen(email: String, viewModel: ClinicViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Logo()

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ColorTarjeta)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Verifica tu correo",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorPrincipal
                )
                Text(
                    text = "Te hemos enviado un enlace de confirmación a\n$email",
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = { viewModel.comprobarVerificacion() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ColorPrincipal)
                ) {
                    Text("Ya he verificado mi correo")
                }
                OutlinedButton(
                    onClick = { viewModel.reenviarCorreo() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reenviar correo", color = ColorPrincipal)
                }
                TextButton(onClick = { viewModel.logout() }) {
                    Text("Usar otra cuenta", color = ColorPrincipal)
                }
                TextoAyuda("Mira también en la carpeta de spam.")
            }
        }
    }
}

// Selector reutilizable de fecha y huecos libres (usado en reserva y al mover cita)
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FechaYHuecos(
    fechas: List<String>,
    selectedDate: String,
    onFecha: (String) -> Unit,
    huecos: List<String>,
    onHora: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorTarjeta)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fechas.forEach { fecha ->
                    FilterChip(
                        selected = selectedDate == fecha,
                        onClick = { onFecha(fecha) },
                        label = { Text(fecha.substring(5)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (huecos.isEmpty()) {
                Text(
                    text = "No hay huecos libres para este día.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    huecos.forEach { hora ->
                        Button(
                            onClick = { onHora(hora) },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPrincipal)
                        ) {
                            Text(hora, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PatientScreen(user: User, viewModel: ClinicViewModel) {
    val workers by viewModel.workers.collectAsState()
    val selectedWorker by viewModel.selectedWorker.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val tipoSeleccionado by viewModel.tipoSeleccionado.collectAsState()
    val citaAMover by viewModel.citaAMover.collectAsState()
    val occupiedAppointments by viewModel.workerDayAppointments.collectAsState()
    val myAppointments by viewModel.myAppointments.collectAsState()

    var notas by remember { mutableStateOf("") }

    val next14Days = remember {
        (0..13).map { LocalDate.now().plusDays(it.toLong()).toString() }
    }

    val huecosLibres = Horario.calcularHuecosLibres(
        fecha = selectedDate,
        duracion = tipoSeleccionado.duracionMinutos,
        citasDelDia = occupiedAppointments
    )

    Scaffold(
        topBar = {
            BarraSuperior(titulo = "Hola, ${user.nombre}") {
                viewModel.logout()
            }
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
                TituloPaso("1. Especialista")
                Spacer(modifier = Modifier.height(8.dp))
                if (workers.isEmpty()) {
                    Text(
                        "Aún no hay odontólogos registrados.",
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
                TituloPaso("2. Tipo de cita")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TipoCita.entries) { tipo ->
                        FilterChip(
                            selected = tipoSeleccionado == tipo,
                            onClick = { viewModel.selectTipo(tipo) },
                            label = { Text("${tipo.titulo} (${tipo.duracionMinutos} min)") }
                        )
                    }
                }
            }

            item {
                TituloPaso("3. Notas (opcional)")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notas,
                    onValueChange = { if (it.length <= 300) notas = it },
                    label = { Text("Alergias, molestias o comentarios") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                TituloPaso("4. Fecha y hora")
                Spacer(modifier = Modifier.height(8.dp))
                FechaYHuecos(
                    fechas = next14Days,
                    selectedDate = selectedDate,
                    onFecha = { viewModel.selectDate(it) },
                    huecos = huecosLibres,
                    onHora = { hora ->
                        if (selectedWorker != null) {
                            viewModel.bookSlot(hora, notas)
                            notas = ""
                        }
                    }
                )
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Mis Próximas Visitas", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            if (myAppointments.isEmpty()) {
                item {
                    Text("No tienes visitas programadas actualmente.", color = Color.Gray)
                }
            } else {
                items(myAppointments) { cita ->
                    AppointmentCard(
                        cita = cita,
                        titulo = "${cita.fecha}  |  ${cita.horaInicio} - ${cita.horaFin}",
                        subtitulo = "Dr/a. ${cita.trabajadorNombre} · ${cita.motivo} (${cita.duracionMinutos} min)",
                        puedeModificar = viewModel.puedeModificar(cita),
                        onCancel = { viewModel.cancelAppointment(cita) },
                        onMover = { viewModel.empezarMover(cita) }
                    )
                }
            }
        }
    }

    // Diálogo para reprogramar una cita ignorando su propio tramo ocupado
    val cita = citaAMover
    if (cita != null) {
        val huecosParaMover = Horario.calcularHuecosLibres(
            fecha = selectedDate,
            duracion = cita.duracionMinutos,
            citasDelDia = occupiedAppointments,
            citaIgnorada = cita.id
        )
        AlertDialog(
            onDismissRequest = { viewModel.cancelarMover() },
            containerColor = ColorTarjeta,
            title = { Text("Mover cita") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Ahora: ${cita.fecha} de ${cita.horaInicio} a ${cita.horaFin} (${cita.duracionMinutos} min)")
                    Spacer(modifier = Modifier.height(12.dp))
                    FechaYHuecos(
                        fechas = next14Days,
                        selectedDate = selectedDate,
                        onFecha = { viewModel.selectDate(it) },
                        huecos = huecosParaMover,
                        onHora = { hora -> viewModel.confirmarMover(hora) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.cancelarMover() }) {
                    Text("Volver", color = ColorPrincipal)
                }
            }
        )
    }
}

@Composable
fun DatoResumen(valor: String, texto: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(valor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(texto, style = MaterialTheme.typography.bodySmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerScreen(user: User, viewModel: ClinicViewModel) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dayAppointments by viewModel.workerDayAppointments.collectAsState()

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = LocalDate.now()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    )

    LaunchedEffect(datePickerState.selectedDateMillis) {
        val millis = datePickerState.selectedDateMillis
        if (millis != null) {
            val fecha = Instant.ofEpochMilli(millis)
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .toString()
            viewModel.selectDate(fecha)
        }
    }

    val confirmadas = dayAppointments
        .filter { it.estado == AppointmentStatus.CONFIRMADA.name }
        .sortedBy { it.horaInicio }
    val minutosOcupados = confirmadas.sumOf { it.duracionMinutos }
    val hoy = LocalDate.now().toString()
    val horaActual = Horario.aTexto(LocalTime.now().hour * 60 + LocalTime.now().minute)
    val proximaCita = confirmadas.firstOrNull { cita ->
        selectedDate > hoy || (selectedDate == hoy && cita.horaInicio > horaActual)
    }

    Scaffold(
        topBar = {
            BarraSuperior(titulo = "Agenda: Dr/a. ${user.nombre}") {
                viewModel.logout()
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DatePicker(
                    state = datePickerState,
                    title = null,
                    headline = null,
                    showModeToggle = false
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ColorResumen)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DatoResumen(confirmadas.size.toString(), "citas")
                        DatoResumen(proximaCita?.horaInicio ?: "-", "próxima")
                        DatoResumen("${minutosOcupados / 60} h ${minutosOcupados % 60} min", "ocupado")
                    }
                }
            }

            item {
                Text("Citas del día", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            if (confirmadas.isEmpty()) {
                item {
                    Text("No hay pacientes citados para este día.", color = Color.Gray)
                }
            } else {
                items(confirmadas) { cita ->
                    AppointmentCard(
                        cita = cita,
                        titulo = "${cita.horaInicio} - ${cita.horaFin}  |  ${cita.pacienteNombre}",
                        subtitulo = "${cita.motivo} (${cita.duracionMinutos} min)",
                        puedeModificar = true,
                        onCancel = { viewModel.cancelAppointment(cita) },
                        onMover = null
                    )
                }
            }
        }
    }
}

@Composable
fun AppointmentCard(
    cita: Appointment,
    titulo: String,
    subtitulo: String,
    puedeModificar: Boolean,
    onCancel: () -> Unit,
    onMover: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorTarjeta)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = titulo, fontWeight = FontWeight.Bold)
            Text(text = subtitulo, style = MaterialTheme.typography.bodyMedium)

            if (cita.notasPaciente.isNotBlank()) {
                Surface(
                    color = ColorNota,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nota: ${cita.notasPaciente}",
                        color = ColorTextoNota,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            if (puedeModificar) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onMover != null) {
                        OutlinedButton(onClick = onMover) {
                            Text("Mover", color = ColorPrincipal)
                        }
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Cancelar")
                    }
                }
            } else {
                Text(
                    text = "Faltan menos de 24 h: llama a la clínica para cambiarla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}