# SuaraJalan — Pembaca Notifikasi WhatsApp untuk Pengendara Motor

Aplikasi Android native (Kotlin + Jetpack Compose) yang membacakan pesan dan panggilan WhatsApp secara otomatis saat Anda berkendara motor, sehingga Anda dapat mengetahui informasi penting/urgent tanpa harus berhenti dan membuka HP.

## Fitur Utama
- **Mode Berkendara + Deteksi Headset/Bluetooth**: Pesan hanya dibacakan ketika **Mode Berkendara AKTIF** dan perangkat audio eksternal (Bluetooth TWS, interkom helm, atau headset kabel/USB) terhubung — menjaga keamanan dan privasi pesan.
- **Aktivasi Otomatis via Bluetooth Tertentu**: Pilih interkom helm atau TWS pemicu agar Mode Berkendara otomatis aktif saat terhubung (disertai suara konfirmasi singkat *"Mode berkendara aktif"*) dan otomatis mati saat terputus.
- **Filter Kontak & Grup WhatsApp Tertentu**: Mendukung WhatsApp biasa (`com.whatsapp`), bisa memilih kontak langsung dari buku kontak HP atau tulis manual, serta memilih nama grup tertentu (grup lain otomatis diabaikan).
- **Prioritas Kata Kunci Darurat + Pengulangan 2x**: Pesan dari siapa pun yang mengandung kata darurat (default: `penting`, `darurat`, `urgent`, `telepon`, `tolong`, `segera`, `kecelakaan`, `rumah sakit`) tetap dibacakan dengan awalan *"Perhatian, pesan darurat..."* dan dapat diulang 2x otomatis agar tidak terlewat di tengah bising jalan.
- **Peringatan Panggilan WA (Semua Kontak Tersimpan)**: Membacakan panggilan suara/video WhatsApp yang masuk/berlangsung maupun tak terjawab untuk semua kontak yang tersimpan di buku kontak HP.
- **Anti-Spam Chat Beruntun & Ulangi Pesan Terakhir**: Chat beruntun dari pengirim yang sama dalam 30 detik tidak mengulang nama pengirim, ditambah tombol **Ulangi Terakhir** di Beranda maupun bar notifikasi status.
- **Balas Otomatis "Sedang Berkendara"**: Membalas otomatis chat pribadi terpilih via notifikasi (`RemoteInput`) dengan teks yang bisa diedit, jeda *cooldown* per kontak (15/30/60 menit atau 1x per sesi), serta proteksi anti-grup dan anti-loop.
- **Antrean Suara Berurutan (TTS Queue + AudioFocus)**: Pesan yang masuk bersamaan dibacakan berurutan tanpa saling menimpa, dengan ducking audio otomatis (musik/Google Maps mengecil sebentar lalu normal kembali).
- **Batas Panjang Bacaan & Ringkasan Media/Stiker**: Pesan panjang dipotong rapi pada batas kata, tautan URL diubah menjadi *"tautan"*, emoji dibersihkan, dan pesan foto/video/stiker/pesan suara diringkas (mis. *"mengirim foto"*).
- **Simulasi Pesan & Panggilan Bawaan**: Uji filter, chat beruntun, antrean, dan panggilan WA langsung dari Beranda tanpa perlu HP kedua.

## Cara Menjalankan / Build APK
1. Buka folder `SuaraJalan` di **Android Studio** (gunakan **JDK 21** untuk Gradle), atau jalankan lewat terminal PowerShell:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.7.6-hotspot"
   .\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
   ```
2. Hasil build APK:
   - Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
   - Release APK (signed & minified): `app/build/outputs/apk/release/app-release.apk`
3. Pasang di HP Android (minimal Android 8.0 / API 26), lalu aktifkan **Akses Notifikasi** untuk **SuaraJalan**.
   - *Catatan Android 13+ (sideload APK)*: Jika tombol Akses Notifikasi berwarna abu-abu, buka **Info Aplikasi SuaraJalan → titik tiga (⋮) kanan atas → Izinkan setelan yang dibatasi**, lalu aktifkan kembali Akses Notifikasi.
