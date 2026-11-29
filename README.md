# Kyoutify

**Pemutar musik lokal Android dengan tampilan gelap minimalis.** Kyoutify dirancang untuk menemani pengalaman mendengarkan musik yang simpel, nyaman, dan tetap berjalan saat aplikasi berada di latar belakang.

## Fitur

- Memutar koleksi audio lokal di perangkat.
- Playback di latar belakang dengan notifikasi kontrol media.
- Lirik tersinkronisasi.
- Membuat dan mengelola playlist.
- Equalizer dan audio mixer.
- Widget pemutar musik.
- Antarmuka Android modern berbasis Jetpack Compose.

> Ketersediaan fitur dapat berbeda tergantung kondisi pengembangan aplikasi.

## Teknologi

- Kotlin
- Android Gradle Plugin dan Gradle Kotlin DSL
- Jetpack Compose dan Material 3
- AndroidX Media3 / ExoPlayer
- Room dan Preferences DataStore
- Minimum Android: API 24 (Android 7.0)

## Menjalankan dari Android Studio

1. Clone repository ini dan buka folder proyek di Android Studio.
2. Tunggu Gradle menyelesaikan sinkronisasi.
3. Hubungkan perangkat Android atau jalankan emulator dengan Android 7.0 (API 24) atau lebih baru.
4. Jalankan konfigurasi `app`.

Untuk membangun APK debug dari terminal:

```bash
./gradlew assembleDebug
```

Di Windows, gunakan:

```bat
gradlew.bat assembleDebug
```

## Izin aplikasi

Kyoutify meminta izin akses audio untuk menemukan musik lokal. Izin notifikasi dan foreground service digunakan untuk kontrol media dan playback di latar belakang. Berikan izin yang diminta ketika menggunakan fitur terkait.

## Konfigurasi opsional

Template konfigurasi tersedia di [`.env.example`](.env.example). Jika mengembangkan integrasi Gemini, salin template menjadi `.env` dan atur `GEMINI_API_KEY` sesuai kebutuhan. Jangan commit API key, kredensial, atau rahasia lainnya ke repository.

## Struktur proyek

```text
.
├── app/                 # Aplikasi Android
│   └── src/main/        # Manifest, Kotlin, dan resource
├── gradle/              # Version catalog dan konfigurasi Gradle
├── build.gradle.kts     # Konfigurasi Gradle tingkat proyek
└── settings.gradle.kts  # Pengaturan modul
```

## Status

Kyoutify masih dalam pengembangan. Fitur, antarmuka, dan konfigurasi dapat berubah.

## Lisensi

Belum ditentukan. Silakan hubungi pemilik repository sebelum menggunakan atau mendistribusikan ulang proyek ini.
