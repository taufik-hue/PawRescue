# Signed APK dan distribusi

APK pendamping menggunakan build release yang ditandatangani khusus untuk pemeriksaan sebelum konfigurasi. Untuk menyerahkan UAS, bangun APK baru dengan konfigurasi Firebase dan Maps serta keystore yang kamu simpan sendiri.

1. Periksa `app/google-services.json` dan `MAPS_API_KEY` di komputer build. Uji build debug dari HP hingga berhasil membuat laporan dan melihatnya dari akun admin.
2. Di Android Studio pilih **Build → Generate Signed App Bundle or APK → APK**. Pilih modul **app** dan **Create new** untuk membuat keystore pribadi. Letakkan keystore di luar folder project. Simpan alias, password dan cadangan keystore secara pribadi.
3. Tampilkan sertifikat dengan `keytool -list -v -keystore PATH_KEYSTORE -alias ALIAS`. Perintah meminta password secara interaktif. Daftarkan SHA-1 dan SHA-256 release di Firebase. Batasi kunci Maps untuk package dan SHA-1 release. Unduh ulang JSON jika konfigurasi OAuth berubah.
4. Pilih varian **release**, tetapkan folder keluaran, lalu **Finish**. Gunakan tautan **locate** dari Android Studio untuk menemukan APK.
5. Verifikasi dengan `apksigner verify --verbose --print-certs NAMA_FILE.apk` dari SDK Build Tools. Pasang APK pada perangkat uji dan jalankan checklist release. Android mengharuskan sertifikat yang sama untuk pembaruan di atas instalasi lama. Jika sertifikat pemeriksaan awal berbeda, pada perangkat uji hapus instalasi awal sebelum memasang APK milikmu.
6. Untuk dosen, unggah APK final pada penyimpanan yang kamu kelola dan berikan akses unduh kepada penguji, atau gunakan **Firebase App Distribution → Get started → upload APK → tambah penguji → Distribute**. Coba tautannya dengan akun penguji sebelum UAS. Tautan unduhan di percakapan ini tersedia untuk pemilik percakapan. Distribusi kelompok memerlukan tautan dari penyimpanan atau project milikmu.

**Sebelum push ke GitHub**, periksa `git status --ignored`. Source ZIP memuat kode, Gradle Wrapper, dokumentasi, rules dan aset lokal. `local.properties`, `google-services.json`, keystore, password, build output dan `node_modules` dikecualikan. Release produksi selanjutnya harus ditandatangani dengan kunci yang dikelola pemilik aplikasi.

[Panduan penandatanganan Android](https://developer.android.com/studio/publish/app-signing) · [Distribusi APK Firebase](https://firebase.google.com/docs/app-distribution/android/distribute-console)

## Identitas APK yang dilampirkan

| Properti | Nilai |
|---|---|
| Package | com.pawrescue.app |
| Versi | 1.0 (1) |
| Android minimum | API 24 |
| Ukuran | 9,982,072 byte |
| SHA-256 APK | `1cd1f0be8bc497f37b932469509336c8ee4f9b44bd1932de7524ab868799d537` |
| Verifikasi SDK Build Tools | APK Signature Scheme v2 dan v3 valid |
