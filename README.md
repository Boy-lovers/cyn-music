# Cyn Music (Android, Jetpack Compose)

## Build
- GitHub Actions: push isi folder ini ke repo, buka tab Actions > Build APK, unduh artifact `cyn-music-debug-apk`.
- Lokal: JDK 17 + Android SDK 35, lalu `./gradlew assembleDebug`.

**Status: belum pernah dikompilasi penuh atau dijalankan.** Bila build gagal, kirim log error pertamanya.

## Struktur (`app/src/main/java/com/cyn/music`)
`designsystem` (tema, Liquid Glass, motion), `ui` (navigasi, ViewModel, `components`, `screens`),
`model`, `data` (`MusicRepository`, `LyricsRepository`, demo), `media` (antrean, kerangka Media3).
Daftar 25 layar: tab Kamu > "Lihat semua 25 layar".

## Berfungsi di kode (perlu diuji di perangkat)
Navigasi, antrean, favorit, riwayat sesi, timer tidur, pencarian katalog demo, pengaturan tampilan,
bagikan poster PNG, buka lagu di YouTube Music.

## Demo / belum ada
- Tidak ada suara: pemutaran disimulasikan. `CynPlaybackService` belum dihubungkan.
- EQ, Hi-Fi, crossfade, volume: hanya state UI.
- Data hilang saat aplikasi ditutup (belum ada Room/DataStore), musik lokal belum dipindai.
- Widget sistem, overlay island, layar kunci, rutinitas: pratinjau saja.
- Tanya Cyn Music: parser perintah lokal, bukan model AI.
- Sosial, Tebak Lagu, unduhan, backup: belum dibuat.

## Menyambungkan API
Implementasikan `MusicRepository` / `LyricsRepository` di `data`. Catatan: `CynViewModel` dan layar
lirik/ambient masih memanggil data demo secara langsung di beberapa titik (`DemoMusicRepository`,
`DemoLyricsRepository`, `demoLyrics`); ganti di sana, dan ubah pemuatan katalog menjadi asinkron
untuk sumber jaringan. Jangan menaruh rahasia API di dalam APK.

Font: Plus Jakarta Sans (OFL, lihat `licenses/`).
