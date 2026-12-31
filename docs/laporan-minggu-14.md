# Laporan Minggu 14: Integrasi Individu

1. **Tujuan dan ruang lingkup**: Mengintegrasikan API, service, DAO, dan PostgreSQL agar sistem Aset-Pinjam berjalan end-to-end. Lingkup: mengganti repository aset in-memory menjadi JDBC (via DAO core), menambah endpoint peminjaman (ajukan/setujui/pinjam/kembalikan), menyiapkan Dockerfile + docker-compose untuk menjalankan db dan api dari nol, memperbarui UML/asumsi, dan menambah tes asumsi.

2. **Desain**: Arsitektur mengikuti lapisan `controller -> service -> repository/DAO -> PostgreSQL`.
   - Aset: `AsetController` -> `AsetService` -> `AsetRepository` (`JdbcAsetRepository`) -> `AsetDAO`/`JdbcAsetDAO`.
   - Peminjaman: `PeminjamanController` -> `PeminjamanService` -> `JdbcPeminjamanRepository`/`PeminjamanDAO` (`JdbcPeminjamanDAO`) + `AsetRepository`/`AsetDAO`. Validasi bentrok/kuota memakai domain `JadwalPeminjaman`; aturan denda memakai `AturanDenda`/`LayananDenda`.
   - Konfigurasi DB dipusatkan di `DataConfig` (membaca env `DB_URL/DB_USER/DB_PASSWORD`) agar kompatibel dengan `Koneksi`/Docker. Error domain dipetakan seragam lewat `GlobalExceptionHandler` (`KesalahanApi`).

3. **Hasil**: Implementasi kode selesai dan tes asumsi mahasiswa baru lulus (`KeterlambatanDendaTest`, `AsumsiPeminjamanTest`, total 10 test). Tes API week12/week13 dan full suite belum dijalankan penuh di lingkungan ini karena butuh DB PostgreSQL yang sesuai env test/CI. Bukti commit/CI mengikuti proses pengumpulan.

4. **Keputusan dan asumsi**: Dirinci di `docs/asumsi.md` (A-01 s.d. A-07 aturan ambigu + A-08 denda progresif + A-09 integrasi API). Keputusan utama: bentrok interval setengah terbuka, keterlambatan dibulatkan ke hari kalender (lewat 1 menit = 1 hari), kuota hanya DISETUJUI/DIPINJAM, DITOLAK/DIBATALKAN tidak menempati jadwal, status transition mengikuti state machine, endpoint peminjaman berbasis aksi POST.

5. **Kendala dan solusi**:
   - **BOM/encoding file Java saat generate**: file baru sempat mengandung BOM sehingga `javac` gagal (`illegal character: \ufeff`). Solusi: menulis ulang file Java sebagai UTF-8 tanpa BOM.
   - **Konflik kontrak koneksi DB (core `Koneksi` pakai env) vs kebutuhan test Spring**: tes API butuh DB bersih dan context Spring. Solusi: menambah `DataConfig` yang membaca env/property dan `DatabaseReset` (aktif hanya `app.db.reset-on-start=true` pada test profile) untuk membersihkan tabel sebelum context test.
   - **Sinkronisasi status aset saat pinjam/kembali tanpa method update di `AsetRepository` API**: repository API hanya punya simpan/cari/semua/hapus. Solusi: service peminjaman memakai `AsetDAO.perbarui(...)` untuk update status aset; repository JDBC aset tetap dipakai untuk kontrak API aset existing.
   - **Validasi kuota/bentrok harus pakai domain, bukan SQL bisnis di controller**: solusi: service memuat peminjaman aktif lewat repository, lalu memvalidasi dengan `JadwalPeminjaman` dan aturan kuota/jenis aset.

6. **Refleksi**: Bila mengulang, saya akan menambahkan kontrak update eksplisit pada `AsetRepository` API dan endpoint pembatalan/daftar peminjaman sejak awal agar alur status lebih lengkap dan pengujian integrasi endpoint peminjaman bisa otomatis.
