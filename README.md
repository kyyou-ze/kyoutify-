# Kyoutify

**Pemutar musik lokal Android dengan tampilan gelap minimalis.** Kyoutify dirancang untuk menemani pengalaman mendengarkan musik yang simpel, nyaman, dan tetap berjalan saat aplikasi berada di latar belakang.

## Fitur

- Halaman **Beranda** bergaya katalog musik: sapaan personal, kartu horizontal, akses cepat, dan rekomendasi.
- Halaman **Jelajahi** untuk memutar lagu dari katalog publik Internet Archive (tanpa API key, tanpa kuota harian, halaman dapat dimuat terus).
- Login Google melalui Firebase Auth + Android Credential Manager (opsional, aktif setelah dikonfigurasi).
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

Kyoutify meminta izin akses audio untuk menemukan musik lokal. Izin notifikasi dan foreground service digunakan untuk kontrol media dan playback di latar belakang. Pada Android 9 ke bawah, izin tulis storage diminta saat mengunduh lagu online ke `Music/Kyoutify`. Berikan izin yang diminta ketika menggunakan fitur terkait.

## Katalog lagu online

Lagu online diambil dari [Internet Archive Advanced Search API](https://archive.org/advancedsearch.php) dan `metadata` item. API ini terbuka, tidak memerlukan API key, serta tidak punya kuota harian; Kyoutify juga tidak membatasi jumlah halaman yang bisa dimuat. Karena sumbernya koleksi publik, ketersediaan tiap lagu bergantung pada item yang diunggah komunitas.

Selain itu, hasil pencarian juga memuat katalog YouTube Music/Piped/Invidious, Audius, dan Internet Archive. Tombol unduh pada hasil pencarian menyimpan audio ke `Music/Kyoutify` sekaligus mendaftarkannya ke pustaka lokal. Stream yang berhasil di-resolve disimpan sementara dan lagu berikutnya di-antrean di-load di latar belakang agar tombol Next tidak menunggu resolusi ulang.

Animasi splash dan loading memakai aset Lottie (`res/raw/kyoutify_splash.json`, `kyoutify_loading_icon.json`) dengan latar doodle SVG (`res/raw/kyoutify_background.svg`).

## Menyiapkan Login Google (Firebase Auth)

1. Buat project di [Firebase Console](https://console.firebase.google.com/) dan tambahkan aplikasi Android dengan package `com.aistudio.kyoutify.mxqplz`.
2. Unduh `google-services.json` dan letakkan di `app/google-services.json` (file ini tidak boleh di-commit).
3. Di Firebase Console, aktifkan **Authentication → Sign-in method → Google**, lalu simpan SHA-1 aplikasi di pengaturan project.
4. Di Google Cloud Console, ambil **OAuth 2.0 Client ID** bertipe **Web application**, lalu isi `GOOGLE_WEB_CLIENT_ID` di `.env` (lihat [`.env.example`](.env.example)). Gunakan yang bertipe Web, bukan Android client ID.
5. Jalankan ulang Gradle sync. Tombol akun di Beranda akan aktif; tanpa kedua konfigurasi tersebut tombol hanya menampilkan panduan dan aplikasi tetap berfungsi normal.

### GitHub Actions Secrets

Workflow build mendukung secret berikut (Repository **Settings → Secrets and variables → Actions**):

| Secret | Isi | Catatan |
| --- | --- | --- |
| `GOOGLE_SERVICES_JSON_B64` | `app/google-services.json` yang di-base64 | Opsional; mengaktifkan konfigurasi Firebase saat build CI |
| `GOOGLE_WEB_CLIENT_ID` | Web OAuth client ID | Opsional; ditulis ke `.env` saat `ENV_B64` tidak ada |
| `ENV_B64` | seluruh file `.env` yang di-base64 | Opsional; jika ada, ini dipakai apa adanya |
| `DEBUG_KEYSTORE_B64` | `debug.keystore` yang di-base64 | Disarankan; menjaga SHA-1 debug stabil agar Google Sign-In di APK CI tetap valid |

Contoh membuat base64 (Linux/macOS):

```bash
base64 -w 0 app/google-services.json
base64 -w 0 .env
base64 -w 0 debug.keystore   # opsional, agar SHA-1 stabil
```

### Mendaftarkan SHA-1 untuk Google Sign-In

Firebase Google Sign-In butuh SHA-1 dari keystore yang menandatangani APK.

1. **Dari GitHub Actions**: jalankan workflow, buka step **“Show SHA-1 fingerprint (for Firebase)”** di log, lalu salin nilai `SHA1`.
2. **Lokal** (jika punya JDK):
   ```bash
   keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
3. Buka **Firebase Console → Project settings → Your apps → Android app (`com.aistudio.kyoutify.mxqplz`) → Add fingerprint**, tempel SHA-1 (dan SHA-256 bila mau).
4. Unduh ulang `google-services.json`, lalu perbarui secret `GOOGLE_SERVICES_JSON_B64`.

> Penting: APK debug dari CI memakai `debug.keystore`. Jika kamu tidak menyimpan keystore lewat secret `DEBUG_KEYSTORE_B64`, workflow lama akan membuat keystore baru sementara dan SHA-1 akan berubah setiap run — Google Sign-In akan gagal. Set `DEBUG_KEYSTORE_B64` dengan base64 dari keystore debug yang sama dengan yang didaftarkan di Firebase.

Template konfigurasi tersedia di [`.env.example`](.env.example). Salin menjadi `.env` untuk mengisi kredensial. Jangan commit API key, `google-services.json`, atau rahasia lainnya ke repository.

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
