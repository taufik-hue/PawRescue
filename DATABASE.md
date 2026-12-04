# Data dan kebijakan akses

Semua koleksi berada di Firestore `(default)`. Aplikasi menggunakan timestamp server untuk pencatatan waktu.

| Lokasi | Field dan tipe |
|---|---|
| users/{uid} | uid, name, email, phone, photoUrl, role (string), createdAt (timestamp). Google dapat menghasilkan profil awal tanpa nomor telepon. |
| reports/{reportId} | reportId, reporterId, animalName, animalType, condition, description, imageUrl, address, status (string), latitude dan longitude (number), createdAt dan updatedAt (timestamp), history (map). |
| adoption_pets/{petId} | petId, name, animalType, age, gender, description, imageUrl, adoptionStatus (string), createdAt (timestamp), demo (boolean). Status katalog available atau adopted. |
| adoption_requests/{uid}_{petId} | requestId, petId, userId, applicantName, phone, reason, status (string), createdAt (timestamp). Dokumen baru berstatus Menunggu. |

**Riwayat tertanam.** `history` adalah map dengan kunci Menunggu, Diverifikasi, Diproses, Selesai. Setiap entri memiliki `actor` (UID), `time` (timestamp server) dan `note` (string). Riwayat terbatas pada empat tahap. Transaksi mengubah status dan menambahkan satu entri sekaligus. Aturan mempertahankan entri yang sudah ada. Penghapusan laporan sekaligus menghapus riwayatnya.

**Kebijakan.** Pengguna terautentikasi dapat membaca laporan dan katalog. Profil dan pengajuan adopsi dibatasi untuk pemilik dan admin. Pemilik laporan dapat memperbarui isi atau menghapusnya selama Menunggu. Hanya relawan admin dapat memajukan status satu tahap dengan catatan. Admin juga dapat menghapus laporan. Role pengguna baru selalu user. Administrasi role dilakukan dari Firebase Console. Angka Diproses pada dashboard menghitung status Diproses, sedangkan status Diverifikasi tetap termasuk Total dan dapat difilter tersendiri.

**Foto.** `imageUrl` menyimpan path relatif di default bucket, misalnya `reports/{uid}/{reportId}/{uuid}.jpg` atau `pets/demo_milo.webp`. Aplikasi meminta URL unduh dari Firebase Storage saat mengikat foto. Setiap penggantian foto laporan mendapat path baru. Aplikasi menghapus berkas lama setelah transaksi sukses. Jika aplikasi mati di antara upload dan commit atau jaringan putus saat pembersihan, objek tanpa referensi dapat tertinggal. Hapus objek tersebut setelah mencocokkan path dengan dokumen laporan. Storage Rules melindungi objek yang masih dirujuk.

**Adopsi.** ID pengajuan ditentukan oleh UID dan ID hewan. Transaksi memeriksa ketersediaan dan keunikan sebelum menulis. Menambah empat hewan DEMO hanya mengisi ID yang belum ada. Katalog real dapat dikelola oleh pengelola di Firestore dan Storage. Gunakan `demo: false` untuk entri nyata dan isi semua field sesuai tabel.

**Kueri.** Laporan diurutkan menurut createdAt. Katalog disaring menurut adoptionStatus. Untuk skala demonstrasi, pencarian teks dan filter gabungan dijalankan pada daftar yang diterima dari Firestore. Data real-time diperbarui dengan snapshot listener.
