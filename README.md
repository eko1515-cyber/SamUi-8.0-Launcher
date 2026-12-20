# A72 One UI Launcher

Launcher Android berbasis Kotlin + Jetpack Compose, dengan gaya visual terinspirasi Samsung One UI. Dibuat sebagai proyek awal yang bisa dibuka dan dikembangkan di Android Studio.

## Fitur pada versi 1.0.0
- Terdaftar sebagai aplikasi Home/Launcher Android (`CATEGORY_HOME`).
- Jam digital dan tanggal lokal yang diperbarui setiap detik.
- Kartu cuaca yang mengambil suhu dan kode cuaca saat ini dari Open-Meteo setelah pengguna memberi izin lokasi.
- App drawer dengan pencarian dan daftar aplikasi yang dapat dibuka.
- Gesture swipe ke atas untuk membuka app drawer; swipe ke bawah untuk menutup app drawer.
- Animasi masuk/keluar app drawer.
- Dynamic Color pada Android 12+, mengikuti palet wallpaper sistem.
- Mode gelap yang dapat diaktifkan dari pengaturan launcher.

## Persyaratan
- Android Studio terbaru yang mendukung Android Gradle Plugin 8.9.2.
- JDK 17.
- Android SDK Platform 35.
- Perangkat Android 8.0 (API 26) atau lebih baru. Dynamic Color memerlukan Android 12 (API 31) atau lebih baru.

## Cara membuka dan membuat APK
1. Ekstrak ZIP proyek ini.
2. Buka Android Studio → **Open** → pilih folder `A72OneUILauncher`.
3. Tunggu Gradle Sync selesai dan izinkan Android Studio mengunduh dependensi.
4. Sambungkan Galaxy A72 dengan USB debugging aktif, atau gunakan emulator.
5. Pilih **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. APK debug akan berada di `app/build/outputs/apk/debug/app-debug.apk`.
7. Pasang APK di Galaxy A72.
8. Buka **Pengaturan → Aplikasi → Aplikasi default → Aplikasi Home** (nama menu dapat sedikit berbeda), lalu pilih **A72 One UI Launcher**.

## Catatan penting
- ZIP ini berisi source project Android Studio, bukan APK yang sudah dikompilasi. Lingkungan pembuatan ini tidak menyediakan Android SDK/Gradle, sehingga APK tidak dapat dibangun dan diuji di sini.
- Kartu jam/cuaca merupakan bagian dari layar launcher, bukan host untuk Android App Widgets pihak ketiga.
- Kartu cuaca membutuhkan izin lokasi dan koneksi internet. Data cuaca diambil dari Open-Meteo; bila lokasi belum tersedia, tekan kartu cuaca lagi setelah GPS/lokasi aktif.
- Launcher tidak mengganti One UI, Android, panel notifikasi/Quick Settings, layar kunci, atau animasi sistem Samsung. Aplikasi ini hanya mengganti layar Home dan app drawer.
- Versi ini merupakan fondasi fungsional awal. Fitur lanjutan seperti drag-and-drop ikon, halaman home tambahan, widget Android pihak ketiga, backup layout, dan pengaturan grid belum termasuk.
