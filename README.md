# 🦷 OdontoAgenda

> A professional time-tracking and appointment management mobile application designed for dental professionals and patients, built with **Jetpack Compose** and **Firebase**.

## 🚀 About the Project
This is my first Business Intelligence & cross-platform development project. OdontoAgenda streamlines clinic management by allowing patients to book and manage appointments in real-time, while providing staff tools to control their work schedules and organize availability.

## ✨ Key Features
* **Role-Based Access Control (RBAC):** Distinct interfaces and permissions for Patients and Odontologists/Staff, secured with an institutional access code for personnel registration.
* **Real-Time Synchronisation:** Live reactive data streams using Firestore `addSnapshotListener` and Kotlin `callbackFlow` to instantly reflect bookings and cancellations.
* **Modern UI/UX:** Built natively with **Jetpack Compose** following Material Design 3 guidelines.
* **Secure Authentication:** Integrated with Firebase Auth and protected by custom Cloud Firestore security rules.

## 🛠️ Tech Stack
* **UI:** Jetpack Compose, Material Design 3
* **Architecture:** Clean Architecture principles, ViewModel, Repository Pattern
* **Backend & Database:** Firebase Authentication, Cloud Firestore (Real-time database)
* **Language:** Kotlin
