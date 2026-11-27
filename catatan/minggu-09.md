# Catatan Minggu 09: Exception Handling

## Yang saya kerjakan

Saya melengkapi tiga exception domain (`PeminjamanBentrokException`, `KuotaHabisException`, dan `StatusTidakSahException`) dengan konstruktor berparameter agar pesannya menyebut data yang relevan. Di `Peminjaman`, saya mengimplementasikan `ubahStatus` sesuai diagram perpindahan status pada `docs/aturan-bisnis.md` dan melempar `StatusTidakSahException` tanpa mengubah status lama saat perpindahan ditolak. Di `JadwalPeminjaman`, saya mengimplementasikan `ajukan` yang memeriksa bentrok dan kuota laptop sebelum menambahkan data, sehingga jadwal tetap konsisten jika terjadi kegagalan. Saya juga menulis tes mahasiswa untuk keputusan kuota dan jadwal pada `docs/asumsi.md` (A-07).

## Keputusan desain

- Mengikuti A-01, interval peminjaman adalah `[mulai, selesai)`; peminjaman yang selesai tepat saat yang lain mulai tidak bentrok.
- Mengikuti A-07, status DITOLAK dan DIBATALKAN dilewati saat pemeriksaan bentrok karena aset tidak benar-benar dipakai. Pengajuan DIAJUKAN tetap mengunci jadwal, tetapi tidak dihitung dalam kuota; kuota hanya diisi status DISETUJUI dan DIPINJAM milik peminjam yang sama.
- Pemeriksaan bentrok dilakukan lebih dulu daripada kuota agar exception yang dilempar sesuai dengan penyebab utama kegagalan. Keduanya dilakukan sebelum `daftar.add(baru)`, jadi tidak ada penambahan sebagian (*partial update*).
- Peminjam dibedakan berdasarkan `id`-nya, bukan keseluruhan record `Peminjam`, agar dua objek dengan id sama tetap dianggap peminjam yang sama.
- Konstruktor tanpa argumen tetap dipertahankan sebagai pesan umum, sedangkan konstruktor berparameter dipakai oleh kode produksi agar pesan memuat detail yang dibutuhkan tes.

## Kendala

Bagian yang paling mudah tertukar adalah membedakan "menempati jadwal" dengan "menghitung kuota". Saya mengatasinya dengan dua pemeriksaan terpisah: `bentrok` memakai status untuk menentukan apakah rentang waktu masih dikunci, sedangkan penghitungan kuota hanya melihat laptop aktif (DISETUJUI/DIPINJAM). Saya juga berhati-hati supaya status lama tidak berubah ketika `ubahStatus` gagal, dengan memvalidasi sebelum melakukan penugasan.

## Penggunaan AI

- Alat yang dipakai: OpenCode (model Claude/opus-style `big-pickle`).
- Bagian yang dibantu AI: konstruktor ketiga exception domain, metode `Peminjaman.ubahStatus`, metode `JadwalPeminjaman.ajukan` beserta pembantu validasinya, entri A-07 di `docs/asumsi.md`, tes `KeputusanKuotaJadwalTest.java`, dan penulisan catatan ini.
- Prompt utama:
  - "kerjakan @docs/minggu-09.md"
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Saya menolak menyatukan pemeriksaan bentrok dan kuota dalam satu kondisi karena pesan exception menjadi kurang spesifik dan sulit diuji. Saya juga tidak menghapus konstruktor tanpa argumen dari exception lama agar kode lain yang mungkin masih memakainya tetap dapat dikompilasi, tetapi pesannya tidak lagi mengandung "TODO".
- Satu hal yang saya pahami lebih baik sekarang: Validasi domain harus terjadi sebelum mutasi state; dengan begitu exception tidak meninggalkan objek atau koleksi dalam keadaan setengah berubah.
