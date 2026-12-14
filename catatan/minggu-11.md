# Catatan Minggu 11: Persistensi Data dengan DAO dan JDBC

## Yang saya kerjakan
Saya mengimplementasikan `JdbcAsetDAO` untuk menyimpan, mencari, menampilkan, memperbarui, dan menghapus aset. Saya juga mengimplementasikan `JdbcPeminjamanDAO` untuk menyimpan dan membaca peminjaman serta memperbarui statusnya. Query menggunakan `PreparedStatement`, resource JDBC ditutup dengan try-with-resources, dan kesalahan SQL dibungkus sebagai `DataAksesException`.

## Keputusan desain
Saya memakai skema tabel `aset` yang disediakan, dengan kolom khusus untuk atribut tiap jenis aset. Saat membaca baris aset, jenis dan atributnya dipakai melalui `AsetFactory`, lalu status serta kondisi dipulihkan dari database. Saat membaca peminjaman, data peminjam diambil dengan join ke tabel `peminjam`, sedangkan aset dimuat melalui `AsetDAO`.

## Kendala
Tes DAO memerlukan PostgreSQL dan `DB_URL`, yang belum tersedia pada lingkungan ini. Karena itu, 10 tes minggu 11 terkompilasi tetapi dilewati. Sebagai pemeriksaan lain, 59 tes hingga minggu aktif berhasil dijalankan tanpa kegagalan.

## Penggunaan AI
- Alat yang dipakai: OpenAI Codex.
- Bagian yang dibantu AI: implementasi operasi JDBC di `JdbcAsetDAO` dan `JdbcPeminjamanDAO`, serta penyusunan catatan ini.
- Prompt utama: “baca docs/minggu-11.md dan kerjakan menurut docs/minggu-11.md”.
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Saya menggunakan tabel aset tunggal yang tersedia dan memilih join untuk mengambil data peminjam; aset tetap dimuat melalui `AsetDAO` sesuai kontrak di kode.
- Satu hal yang saya pahami lebih baik sekarang: `PreparedStatement` memisahkan nilai input dari perintah SQL, sedangkan DAO menjaga agar akses database tidak tersebar ke logika lain.
