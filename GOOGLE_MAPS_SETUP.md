# Mengaktifkan peta dan GPS

1. Di Google Cloud Console pilih project yang digunakan PawRescue. Pastikan billing tersedia untuk Maps Platform. Di **APIs & Services → Library** aktifkan **Maps SDK for Android**.
2. Di **Credentials → Create credentials → API key**, buat kunci. Pada **Application restrictions** pilih **Android apps**, tambahkan `com.pawrescue.app` dan SHA-1 dari sertifikat build yang akan dipasang. Pada **API restrictions** pilih **Restrict key → Maps SDK for Android**.
3. Di **local.properties** pada root project, pertahankan baris `sdk.dir` dari Android Studio. Tambahkan baris `MAPS_API_KEY=` dan isi setelah tanda sama dengan menggunakan nilai sebenarnya. Alternatif CI adalah environment variable dengan nama yang sama. Berkas ini diabaikan Git. Pembatasan package, SHA-1 dan API tetap diperlukan karena aplikasi Android membawa nilai yang digunakan SDK.
4. Lakukan sync, build, dan pasang ulang. Untuk build release, tambahkan juga SHA-1 sertifikat release atau gunakan key release tersendiri. Gunakan HP dengan Google Play services atau AVD Google APIs/Google Play.

[Sumber resmi penyiapan Maps SDK](https://developers.google.com/maps/documentation/android-sdk/start) · [Pembatasan API key](https://developers.google.com/maps/api-security-best-practices)

## Uji perangkat

Buka **Buat Laporan → Gunakan Lokasi Saya**. Berikan izin lokasi ketika diminta. Pada emulator, set posisi melalui **Extended controls → Location**. Saat titik muncul, geser pin atau ketuk lokasi lain. Alamat berasal dari Android Geocoder jika tersedia, dengan koordinat sebagai pengganti saat alamat jalan belum ditemukan. Tekan **Konfirmasi Lokasi** dan periksa teks serta pratinjau pada formulir.

Ulangi dengan izin ditolak. Ketuk peta secara manual dan konfirmasi. Setelah laporan terkirim, buka **Laporan → Peta Laporan**, pilih status dan ketuk pin. Kartu bawah harus membuka laporan yang sesuai.

| Gejala | Pemeriksaan |
|---|---|
| Aplikasi meminta kunci | Pastikan nama properti benar dan APK dibangun setelah pengisian key. |
| Peta kosong atau abu-abu | Periksa internet, Maps SDK, billing, package, SHA-1, dan pesan otorisasi Google Maps Android API di Logcat. |
| Posisi perangkat belum tersedia | Aktifkan layanan lokasi atau set titik emulator. Pengguna bisa langsung mengetuk peta untuk melanjutkan. |
