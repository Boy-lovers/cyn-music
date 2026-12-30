# Cyn Music: Tahap 3

Unggah isi folder ini, Actions > Build APK. Bila merah, kirim isi "Ringkasan galat" atau `build.log`.
Pasang menimpa Tahap 2; data lama tetap ada. Dua dependensi AndroidX (lifecycle-runtime-ktx 2.8.7,
savedstate-ktx 1.2.1) ditulis eksplisit untuk overlay.

Dynamic Island: Pengaturan > Dynamic Island, aktifkan, beri izin, putar lagu, lalu keluar dari aplikasi.

Batasan:
- Kaca overlay berupa gradien translusen dan rim cahaya. Android tidak mengizinkan overlay memburamkan aplikasi di belakangnya.
- Waveform bersifat dekoratif, bukan analisis audio.
- Ketukan di area bilah status ditangkap sistem; atur posisi kapsul di bawahnya bila perlu.
- Video memakai stream progresif YouTube, sehingga resolusinya terbatas (umumnya 360p).
