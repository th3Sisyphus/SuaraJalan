# SuaraJalan — Pembaca Notifikasi WhatsApp untuk Pengendara Motor

Aplikasi Android native (Kotlin + Jetpack Compose) yang membacakan pesan masuk WhatsApp secara otomatis saat Anda berkendara motor, sehingga Anda bisa mengetahui apakah pesan bersifat **urgent** tanpa harus berhenti dan membuka HP.

## Fitur Utama
- **Mode Berkendara + Deteksi Headset/Bluetooth**: Pesan hanya dibacakan ketika **Mode Berkendara AKTIF** dan perangkat audio eksternal (Bluetooth TWS, interkom helm, atau headset kabel/USB) terhubung — menjaga keamanan dan privasi pesan.
- **Filter Kontak & Grup WhatsApp Tertentu**: Mendukung WhatsApp biasa (`com.whatsapp`), bisa memilih kontak langsung dari buku kontak HP atau tulis manual, serta memilih nama grup tertentu (grup lain otomatis diabaikan).
- **Prioritas Kata Kunci Darurat**: Pesan dari siapa pun yang mengandung kata darurat (default: `penting`, `darurat`, `urgent`, `telepon`, `tolong`, `segera`, `kecelakaan`, `rumah sakit`) tetap dibacakan dengan awalan *"Perhatian, pesan darurat..."*.
- **Antrean Suara Berurutan (TTS Queue + AudioFocus)**: Pesan yang masuk bersamaan dibacakan berurutan tanpa saling menimpa, dengan ducking audio otomatis (musik/Google Maps mengecil sebentar lalu normal kembali).
- **Batas Panjang Bacaan & Ringkasan Media/Stiker**: Pesan panjang dipotong rapi pada batas kata, tautan URL diubah menjadi *"tautan"*, emoji dibersihkan, dan pesan foto/video/stiker/pesan suara diringkas (mis. *"mengirim foto"*).
- **Simulasi Pesan Bawaan**: Uji seluruh filter dan antrean suara langsung dari Beranda tanpa perlu HP kedua.

## Cara Menjalankan / Build APK
1. Buka folder `SuaraJalan` di **Android Studio** (atau jalankan lewat terminal dengan JDK 21):
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
2. APK debug hasil build berada di:
   `app/build/outputs/apk/debug/app-debug.apk`
3. Pasang di HP Android (minimal Android 8.0 / API 26), lalu aktifkan **Akses Notifikasi** untuk **SuaraJalan**.
   - *Catatan Android 13+ (sideload APK)*: Jika tombol Akses Notifikasi berwarna abu-abu, buka **Info Aplikasi SuaraJalan → titik tiga (⋮) kanan atas → Izinkan setelan yang dibatasi**, lalu aktifkan kembali Akses Notifikasi.
