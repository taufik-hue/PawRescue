# Catatan pengembangan · PawRescue
## Tahap 1 — analisis dan rencana
Project dibuat dari awal. Referensi berisi sembilan komposisi: splash dengan ilustrasi di bawah, login berkolom tunggal, beranda dengan CTA dan daftar, formulir dengan foto di atas, peta dengan kartu bawah, detail dengan timeline, profil, grid adopsi, dan dashboard admin lanskap. Registrasi, pencarian laporan, pemilihan titik, serta pengajuan adopsi mengikuti bahasa visual yang sama. Pada ponsel sempit statistik admin disusun 2 × 2.
Urutan kerja: sumber daya dan XML → navigasi → repository/VM → Firebase dan rules → perangkat/peta → admin/adopsi → pengujian, build, distribusi.
Tidak ada project Gradle, konfigurasi Firebase, kunci Maps, atau kunci rilis sebelumnya dalam lampiran. Baseline dipatok pada AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, JDK 17 dan API 35.

## Tahap 2–4 — XML, navigasi, dan data
Layout XML, tema Material 3, font Poppins lokal dan aset ilustrasi disiapkan. Build awal tertahan saat mengunduh plugin. Koneksi Gradle dipulihkan, lalu konflik atribut scaleType diperbaiki. Navigasi Fragment, ViewBinding, SessionViewModel, ActionViewModel, repository, listener dan transaksi ditambahkan. Build transisi mencatat kelas layar yang masih dalam pengerjaan.

## Tahap 5–7 — Firebase, perangkat, admin, dan adopsi
Auth email/Google, profil, Firestore, Storage, alur CRUD dan timeline diterapkan. Kamera, galeri, izin lokasi dan peta dalam aplikasi terhubung ke form. Admin dapat menindaklanjuti laporan dan mengisi katalog DEMO. Build debug, release, dan APK pengujian berhasil setelah impor R di layar peta dan formulir diperjelas.

## Tahap 8–9 — pengujian dan koreksi
Lima unit test validasi dan transisi status lulus. Emulator Firestore menjalankan 27 pemeriksaan akses. Pemeriksaan Storage menemukan unggahan ulang ke path yang sama. Rules diperketat dengan pemeriksaan resource kosong dan delapan kasus Storage kemudian lulus. Pengujian perangkat dan pengemasan dicatat di bagian akhir.

## Tahap 10 — rilis, bukti uji, dan panduan UAS

- Native Android dengan 11 halaman utama pada brief beserta layar registrasi, detail/pengajuan adopsi, pengaturan akun dan pemilih lokasi. Referensi asli ada di design/pawrescue-reference.png. Poppins dan aset visual tersedia lokal.
- Paket sumber telah dibangun dalam varian debug dan release. APK pendamping adalah build release prakonfigurasi bertanda tangan khusus pemeriksaan, dengan package com.pawrescue.app. Pasang konfigurasi milikmu dan buat signed APK sendiri untuk demonstrasi yang memakai cloud.
- JVM menjalankan 5 unit test. Firebase Emulator Suite menjalankan 5 pemeriksaan Auth, 27 Firestore, dan 8 Storage.
- Pada Android 9 (API 28 x86), dua pengujian antarmuka memeriksa alur splash/registrasi, isian sesudah rekreasi Activity, navigasi laporan, form, peta tanpa key, detail, adopsi, profil dan dashboard. Skenario tampilan menggunakan profil berlabel DEMO yang hanya ada dalam kode pengujian.
- Pengujian instrumentasi ketiga menjalankan **SDK Firebase Android** melalui repository aplikasi ke emulator Auth, Firestore dan Storage. Skenario mencakup registrasi/login/logout dua akun sementara, upload dan download foto yang dicocokkan byte demi byte, tambah/edit/hapus laporan, verifikasi tiga transisi relawan, empat entri timeline, pengisian katalog, pengajuan adopsi, penolakan duplikat dan penolakan hapus setelah selesai. Hasil instrumentasi **OK (3 tests)**.
- Uji tangkapan layar awal menunjukkan dialog proses System UI pada emulator tanpa akselerasi hardware. Pengujian diulang pada emulator Android yang berhasil membuka aplikasi. Login tampil dan form dapat discroll. Tidak ada pemeriksaan kesamaan piksel menyeluruh dengan kolase.
- Dokumentasi tersedia di README, FIREBASE_SETUP, GOOGLE_MAPS_SETUP, DATABASE, TEST_CHECKLIST, RELEASE dan DEMO_UAS. Tautan unduh APK dan source tersedia pada hasil percakapan.

### Yang memerlukan project atau perangkat pengguna

Login Google melalui OAuth, layanan Google Maps dengan tile asli, lokasi GPS perangkat, alur kamera/galeri dari aplikasi sistem, dan transaksi pada Firebase cloud milik pengguna masih memerlukan uji penerimaan. Foto pada pengujian instrumentasi berasal dari aset uji lokal. Pengaktifan billing dan deployment rules pada project pengguna belum dilakukan. Distribusi ke dosen menggunakan APK yang dibangun kembali setelah konfigurasi. Panduan release mencantumkan langkah membuat tautan untuk penguji.

Build final dengan :app:assembleDebug, :app:assembleRelease, :app:assembleDebugAndroidTest, :app:testDebugUnitTest dan :app:lintDebug berhasil. Lint mencatat 0 error dan 27 peringatan, termasuk saran autofill, kompatibilitas atribut tampilan, dan saran Android SDK. Identitas APK terlampir dalam RELEASE.md.

Pemeriksaan instalasi akhir: APK release bertanda tangan dipasang langsung pada emulator Android 9 setelah pengujian debug. MainActivity dibuka, hierarki layar memuat PawRescue, tombol Masuk dan petunjuk konfigurasi Firebase. Crash buffer Android kosong selama pemeriksaan ini. Tiga pengujian instrumentasi juga lulus kembali pada build final.
