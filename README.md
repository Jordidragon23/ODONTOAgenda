# 🦷 OdontoAgenda

Aplicación Android nativa para gestionar reservas de citas en clínicas dentales pequeñas (1 a 5 gabinetes), desarrollada como Proyecto de Fin de Ciclo de Desarrollo de Aplicaciones Multiplataforma (CFGS DAM - ILERNA).

## Características principales ✨
- **Dos perfiles de usuario:** vista de reserva para pacientes y agenda diaria con resumen para odontólogos.
- **Cálculo dinámico de huecos libres:** disponibilidad calculada en tramos de 15 minutos según la duración de cada tratamiento (revisión 20 min, urgencia 30 min, limpieza bucal 45 min y empaste 60 min).
- **Gestión completa de citas:** reserva en tiempo real, consulta de próximas visitas, notas opcionales del paciente y opción de mover o cancelar con más de 24 horas de antelación.
- **Registro seguro:** verificación por correo electrónico y código de clínica para dar de alta odontólogos.

## Tecnologías utilizadas🛠️
- **Lenguaje e interfaz:** Kotlin y Jetpack Compose (Material 3).
- **Arquitectura:** patrón MVVM con `StateFlow`, corrutinas y capa de repositorios.
- **Backend en la nube:** Firebase Authentication (registro y verificación de correo) y Cloud Firestore (sincronización en tiempo real).
- **Pruebas:** JUnit 4 para pruebas unitarias sobre la lógica de horarios (`HorarioTest`).

## Compilación y ejecución🚀
1. Abrir el proyecto en **Android Studio** y sincronizar las dependencias con Gradle.
2. El proyecto incluye `app/google-services.json`, conectado al Firebase de la app. Para usar otro proyecto de Firebase, sustituirlo por el suyo (con Authentication por correo/contraseña y Cloud Firestore activos).
3. Ejecutar la aplicación en un emulador o dispositivo con **Android 9.0 (API 28)** o superior.## 
4. Para lanzar los tests unitarios: clic derecho sobre `HorarioTest` → **Run 'HorarioTest'**.
