# Menghubungkan Firebase

## 1. Daftarkan aplikasi

1. Masuk ke Firebase Console, buat project, kemudian pilih **Add app → Android**.
2. Isi Android package name dengan **com.pawrescue.app**. Jalankan `./gradlew signingReport` atau `.\gradlew.bat signingReport` untuk SHA-1 dan SHA-256 build debug. Tambahkan fingerprint dari sertifikat yang benar untuk setiap build yang akan dipakai.
3. Unduh **google-services.json**. Tempatkan berkas di folder **app/**, sejajar dengan `app/build.gradle.kts`. Pastikan namanya persis dan bukan hasil unduh dengan akhiran seperti `(1)`. File masuk daftar pengecualian Git.
4. Jalankan Gradle Sync. Plugin Google Services diterapkan otomatis ketika file tersedia. Jika lokasi atau package salah, perbaiki file lalu build ulang.

[Sumber resmi pemasangan Firebase Android](https://firebase.google.com/docs/android/setup)

## 2. Aktifkan login

Di **Build → Authentication → Sign-in method**, aktifkan **Email/Password**. Untuk login Google, aktifkan provider **Google**, tentukan support email, dan pastikan SHA sertifikat ada di **Project settings → Your apps**. Unduh ulang konfigurasi Android setelah mengaktifkan provider. Project membaca web client ID dari resource yang dihasilkan Google Services. Gunakan perangkat dengan Google Play services dan akun Google. Tombol Google memerlukan web OAuth client yang tersedia pada konfigurasi.

[Sumber resmi Google Sign-In Android](https://firebase.google.com/docs/auth/android/google-signin)

## 3. Firestore dan Storage

Buat **Cloud Firestore**, database bernama **(default)** dalam mode produksi. Pada **Storage**, buat default bucket dan pilih lokasi yang sesuai. Cloud Storage for Firebase memerlukan project pada paket Blaze. Periksa akun penagihan dan pilihan biaya sebelum mengaktifkannya. Setelah bucket dibuat, unduh kembali `google-services.json` agar memuat `storage_bucket`.

[Persyaratan paket Cloud Storage](https://firebase.google.com/docs/storage/faqs-storage-changes-announced-sept-2024)

## 4. Terapkan aturan akses

Di Firebase Console, salin isi **firestore.rules** ke **Firestore Database → Rules**, lalu pilih **Publish**. Salin **storage.rules** ke **Storage → Rules**, lalu **Publish**. Saat menerapkan aturan lintas layanan untuk pertama kali, berikan izin yang diminta Firebase agar Storage Rules dapat membaca dokumen Firestore.

Alternatif melalui Firebase CLI, dari root project:

```sh
firebase login
firebase deploy --only firestore:rules,storage --project ID_PROJECT_MILIKMU
```

Ganti `ID_PROJECT_MILIKMU` dengan project ID yang telah didaftarkan. Periksa target sebelum deploy. Kedua berkas aturan dan pemetaannya di `firebase.json` sudah disertakan.

[Aturan lintas layanan Storage dan Firestore](https://firebase.google.com/docs/storage/security/rules-conditions)

## 5. Buat akun admin

Daftar dari aplikasi seperti pengguna biasa. Buka dokumen **users/{uid}** di Firestore Console, cocokkan kolom email, lalu ubah nilai string **role** dari **user** menjadi **admin**. Keluar dan masuk kembali. Pendaftaran pengguna lain tetap menghasilkan role user. Pengubahan role dilakukan oleh pengelola project melalui konsol terpercaya.

## 6. Periksa koneksi sebelum demonstrasi

1. Daftar akun masyarakat. Cocokkan UID pada Authentication dengan ID dokumen `users`.
2. Unggah satu foto dan kirim laporan setelah Maps terhubung. Periksa objek JPEG di Storage serta dokumen `reports` dengan koordinat dan riwayat awal.
3. Masuk sebagai admin di perangkat kedua, verifikasi laporan dan tulis catatan. Buka kembali detail pada akun masyarakat.
4. Gunakan tombol **Tambahkan 4 hewan DEMO** pada Dashboard Admin. Pastikan dokumen katalog dan foto muncul. Kirim satu pengajuan dari akun masyarakat, lalu periksa `adoption_requests`.

| Gejala | Pemeriksaan |
|---|---|
| Pesan sambungkan Firebase | Pastikan JSON berada di modul app, lakukan sync, build, dan pasang APK terbaru. |
| Akun dibuat tetapi profil gagal dibuka | Periksa Firestore default, rules, dan jaringan. Masuk ulang untuk melanjutkan pembuatan profil yang belum tersimpan. |
| Akses ditolak | Periksa project tujuan, pengguna aktif, role, status laporan dan versi rules. |
| Login Google gagal | Periksa provider, SHA dari APK yang **terpasang**, web client ID, dan konfigurasi terbaru. |
| Foto gagal tersimpan | Periksa bucket, paket layanan, izin lintas layanan, dan rules pada project yang sama. |
