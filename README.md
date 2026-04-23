# 📱 Fingerprint Attendance System

## 📌 Overview

Fingerprint Attendance System ek Android-based application hai jo users ki attendance ko biometric (fingerprint) authentication ke through manage karta hai. Is system ka main purpose manual attendance ko replace karna aur accuracy improve karna hai.

---

## 🚀 Features

* 🔐 Fingerprint Authentication (Biometric Login)
* 👤 User Registration & Profile Management
* 📋 User List View
* 🕒 Attendance History Tracking
* 🔄 Sync User Data (API Integration)
* ⚙️ Settings Management

---

## 🛠️ Tech Stack

* **Language:** Kotlin / Java
* **Platform:** Android
* **Architecture:** MVVM (recommended)
* **Database:** Room / SQLite
* **API:** REST API (User Sync)
* **Tools:** Android Studio, Git

---

## 📂 Project Structure

```
app/
 ├── ui/                # Activities & Fragments
 ├── adapter/           # RecyclerView Adapters
 ├── model/             # Data Models
 ├── network/           # API Calls
 ├── utils/             # Helper Classes
 └── database/          # Local DB
```

---

## ⚙️ Installation

1. Clone the repository:

```bash
git clone https://github.com/your-username/fingerprint-attendance.git
```

2. Open in Android Studio
3. Sync Gradle
4. Run the app on a real device (Fingerprint required)

---

## 📱 Screenshots

* User Registration Screen
* Fingerprint Scanner Screen
* Attendance History
* Settings

(Add your screenshots here)

---

## 🔑 Requirements

* Android device with fingerprint sensor
* Android 8.0 (API 26) or above
* Internet connection (for sync)

---

## 📡 API Integration

* User data sync hota hai remote server se
* Endpoints:

  * `/api/mobile/users`
  * `/api/mobile/users/user-history`

---

## ❗ Known Issues

* Inactive account error during profile update
* Fingerprint not supported on emulator

---

## 🤝 Contribution

Pull requests are welcome. For major changes, please open an issue first to discuss what you would like to change.

---

## 📄 License

This project is licensed under the MIT License.

---

## 👨‍💻 Developer

**Suleman Afzal**

---
