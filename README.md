# PawRescue

Aplikasi UAS Mobile Programming untuk melaporkan hewan terlantar, memilih lokasi penemuan, dan memantau penanganan oleh relawan. Tersedia katalog hewan dan pengajuan adopsi. Bahasa antarmuka adalah bahasa Indonesia.

**Mulai di sini.** Buka folder yang berisi `settings.gradle.kts` di Android Studio. Pakai JDK 17, Android SDK Platform 35 dan Build Tools 34.0.0. Project memakai Gradle Wrapper 8.9, AGP 8.7.3, Kotlin 2.0.21, minSdk 24 dan application ID `com.pawrescue.app`.

1. Ikuti [FIREBASE_SETUP.md](FIREBASE_SETUP.md). Simpan konfigurasi Android yang asli di `app/google-services.json`. Aktifkan Auth, Firestore dan Storage, kemudian terapkan kedua berkas rules.
2. Ikuti [GOOGLE_MAPS_SETUP.md](GOOGLE_MAPS_SETUP.md). Masukkan kunci Maps milik project ke `local.properties` pada root project.
3. Klik **Sync Project with Gradle Files**, pilih modul **app**, lalu **Run** pada HP atau emulator dengan Google Play services. Aktifkan koneksi internet saat masuk, menyimpan laporan, atau mengajukan adopsi.
4. Daftarkan satu akun masyarakat dan satu akun relawan. Melalui Firebase Console ubah role akun relawan menjadi `admin`, lalu masuk ulang. Admin dapat menambahkan empat hewan berlabel **DEMO** dari dashboard. Beranda memakai data laporan yang benar-benar dikirim.
5. Jalankan [TEST_CHECKLIST.md](TEST_CHECKLIST.md), lalu gunakan [DEMO_UAS.md](DEMO_UAS.md) untuk presentasi. Langkah distribusi ada di [RELEASE.md](RELEASE.md).

Di Windows PowerShell, jalankan `.\gradlew.bat assembleDebug testDebugUnitTest`. Di Linux atau macOS:

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew lintDebug
```

**APK pendamping** dapat dipasang untuk memeriksa layar awal dan registrasi. APK itu dibangun sebelum konfigurasi Firebase dan Maps tersedia. Pesan konfigurasi di layar masuk memang diharapkan. Setelah memasang konfigurasi pada source, lakukan build ulang untuk menjalankan layanan pada project milikmu.

## Alur dan hak akses

| Area | Perilaku |
|---|---|
| Akun | Registrasi dengan nama, email, telepon, password. Sesi Firebase bertahan ketika aplikasi ditutup. Keluar menghapus sesi. Tombol Google memerlukan OAuth. |
| Laporan | Foto wajib dari kamera atau galeri. Ketuk peta atau gunakan GPS, periksa alamat, lalu konfirmasi. Daftar dapat dicari dan disaring. |
| Pemilik | Dapat mengedit atau menghapus laporannya selama berstatus Menunggu. Penghapusan memerlukan konfirmasi. |
| Relawan | Melihat statistik dan detail, memverifikasi, memproses, dan menyelesaikan laporan dengan catatan. Setiap perubahan tercatat dalam timeline. |
| Peta | Filter status dan pin berwarna. Ketuk pin untuk melihat foto, status dan detail. Saat izin GPS ditolak, pilih titik secara manual. |
| Adopsi | Cari hewan, periksa detail, isi nama, nomor telepon, dan alasan. Setiap akun dapat mengajukan satu kali per hewan. |
| Profil | Riwayat laporan pribadi, pengaturan nama/telepon, bantuan, dan preferensi notifikasi. Ikon lonceng beranda membuka pembaruan status dalam aplikasi. |

## Struktur

```text
app/src/main/java/com/pawrescue/app/
  data/model/         model dan urutan status
  data/repository/    Auth, Firestore, Storage dan transaksi
  viewmodel/          data sesi, state tindakan, SavedStateHandle
  ui/                 host, navigasi dan komponen bersama
    auth/ home/ report/ map/ adoption/ profile/
  utils/              validasi dan konversi foto
app/src/main/res/     layout XML, ikon, font lokal, string
app/src/test/         pengujian JVM
app/src/androidTest/  pengujian pada Android
tests/rules/          pengujian akses dengan Firebase Emulator Suite
design/               gambar referensi asli
```

Layar Fragment menggunakan ViewBinding. SessionViewModel menyediakan data Firestore melalui StateFlow. ActionViewModel mempertahankan operasi saat rotasi dan menyampaikan hasil ke layar yang aktif. Repository memusatkan akses layanan. Field formulir Android dipulihkan melalui state view, sedangkan URI foto, versi laporan dan titik peta disimpan pada SavedStateHandle.

Sumber status build dan batas verifikasi ada di [PROJECT_STATUS.md](PROJECT_STATUS.md). Skema dan hak akses terperinci ada di [DATABASE.md](DATABASE.md).

## Aset visual

Logo, ilustrasi bawah splash dan empat foto kecil untuk katalog DEMO diambil sebagai elemen terpisah dari referensi yang diberikan. Layar dibangun dengan komponen Android. Foto laporan berasal dari unggahan pengguna. Poppins disertakan dalam empat bobot dengan lisensi di `licenses/Poppins-OFL.txt`. Untuk distribusi umum, pastikan hak penggunaan aset referensi atau ganti dengan aset milik studio/tim.
