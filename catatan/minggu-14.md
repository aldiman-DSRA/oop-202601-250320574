# Catatan Minggu 14: Integrasi Individu

## Yang saya kerjakan
Saya mengganti penyimpanan aset API dari in-memory menjadi implementasi JDBC (`JdbcAsetRepository`) yang membungkus `AsetDAO`/`JdbcAsetDAO` dari modul core, lalu menonaktifkan `InMemoryAsetRepository` sebagai bean aktif. Saya menambah endpoint peminjaman (`/api/peminjaman`) untuk ajukan, setujui, pinjam, dan kembalikan dengan lapisan controller-service-repository/DAO, memakai `JadwalPeminjaman`, `PeminjamanDAO`, dan `AturanDenda`/`LayananDenda`. Saya juga menambah `Dockerfile` API, memperluas `docker-compose.yml` agar menjalankan db+api, memperbarui asumsi/UML/laporan, dan menambah tes asumsi mahasiswa.

## Keputusan desain
- Repository API aset memakai JDBC lewat DAO core agar tidak ada SQL di controller/service dan kontrak `AsetRepository` tetap sama.
- Validasi bentrok/kuota peminjaman dilakukan di service dengan `JadwalPeminjaman` (domain) dan data aktif dari repository/DAO; transisi status memakai `Peminjaman.ubahStatus()` agar state machine tetap jadi sumber kebenaran.
- Endpoint peminjaman memakai aksi POST (`/ajukan` implisit lewat POST root, `/setujui`, `/pinjam`, `/kembalikan`) karena transisi status adalah aksi domain, bukan update bebas.
- Konfigurasi DB dibaca dari env (`DB_URL/DB_USER/DB_PASSWORD`) lewat `DataConfig`; test API memakai `app.db.reset-on-start=true` untuk membersihkan tabel sebelum context Spring.
- Detail keputusan ambigu dicatat di `docs/asumsi.md` (A-01 s.d. A-07, A-09).

## Kendala
- File Java yang digenerate sempat ber-encoding BOM sehingga compile gagal; diperbaiki dengan menulis ulang UTF-8 tanpa BOM.
- Perubahan ke JDBC membuat tes API butuh database; diselesaikan dengan konfigurasi env/compose dan reset DB khusus test.
- `AsetRepository` API tidak punya method update, sementara pengembalian/peminjaman perlu mengubah status aset; solusinya memakai `AsetDAO.perbarui()` di service peminjaman.

## Penggunaan AI
- Alat yang dipakai: OpenCode (agent AI).
- Bagian yang dibantu AI: perancangan struktur integrasi, pembuatan kelas JDBC repository/config/service/controller peminjaman, Dockerfile/docker-compose, pembaruan asumsi/laporan/catatan, dan tes asumsi.
- Prompt utama: "Kerjakan tugas Minggu 14 (Integrasi Individu) pada proyek Aset-Pinjam ini sesuai docs/minggu-14.md..." (minta baca file acuan, implementasi JDBC/endpoint peminjaman/docker/UML/asumsi/laporan, dan verifikasi).
- Yang saya ubah atau tolak dari saran AI, dan alasannya: saya memperbaiki masalah encoding BOM dan menyesuaikan konfigurasi DB/reset test agar cocok dengan cara kerja `Koneksi`/CI; saya juga memilih `AsetDAO.perbarui()` untuk update status aset karena kontrak `AsetRepository` API tidak menyediakan update.
- Satu hal yang saya pahami lebih baik sekarang: integrasi lapisan lebih mudah dijaga kalau controller tetap tipis dan aturan domain (state machine/bentrok/kuota) tetap dipanggil dari service/domain, bukan ditulis ulang sebagai SQL atau logika di controller.
