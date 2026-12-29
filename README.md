# Cyn Music 0.2 (Android, Jetpack Compose)

## Build
- GitHub Actions: push isi folder ini (termasuk `.github`), buka Actions > Build APK, unduh `cyn-music-debug-apk`.
- Lokal: JDK 17 + Android SDK 35, lalu `./gradlew testDebugUnitTest assembleDebug`.

**Status: belum pernah dikompilasi penuh atau dijalankan di perangkat.** Hanya tes logika murni yang dijalankan.
Bila build gagal, kirim baris `e:` pertama dari log.

## Live
Pencarian & stream YouTube (NewPipeExtractor), ExoPlayer + notifikasi media, video progresif, lirik (LrcLib,
Lyrics.ovh), musik lokal, antrean, favorit, playlist, riwayat, statistik, streak, kilas balik, timer,
equalizer/bass/loudness/virtualizer perangkat, kecepatan & nada, cache 512 MB.

## Penting
- Ekstraksi stream YouTube bertentangan dengan Ketentuan Layanan YouTube, tidak lolos Play Store, dan bisa
  berhenti berfungsi sewaktu-waktu (perbarui versi NewPipeExtractor).
- NewPipeExtractor berlisensi GPL-3.0: bila APK dibagikan, kode sumber aplikasi harus dibuka dengan lisensi yang sesuai.

## Belum ada / pratinjau
- Widget, island, dan gaya layar kunci (dari Tampilan & performa) hanya pratinjau di dalam aplikasi.
- Unduhan permanen, sosial (Dengar Bersama, Titik Temu, Tebak Lagu), rutinitas otomatis, backup, terjemahan lirik,
  dan tata letak lanskap tidak ada. Tombol demonya dihapus.
- "Tanya Cyn Music" adalah parser perintah, bukan model AI.

## Cek di perangkat
Putar lagu, matikan layar sampai pindah lagu, tombol notifikasi, switch Video, tarik mini player,
geser lensa dock, Pengaturan > Data & Uji Streak.
