# Catatan Minggu 14: Integrasi Individu

## Yang saya kerjakan
Saya mengganti penyimpanan aset API dari in-memory menjadi implementasi JDBC (`JdbcAsetRepository`) yang membungkus `AsetDAO`/`JdbcAsetDAO` dari modul core, lalu menonaktifkan `InMemoryAsetRepository` sebagai bean aktif. Saya memperluas `JdbcPeminjamanDAO` di core agar **seluruh SQL berada satu-satunya di paket DAO**, dan membuat `JdbcPeminjamanRepository` di api hanya meneruskan panggilan ke DAO tersebut. Endpoint peminjaman (`/api/peminjaman`) mencakup ajukan, lihat, setujui, tolak, batalkan, pinjam, dan kembalikan dengan lapisan controller-service-repository/DAO, memakai `JadwalPeminjaman`, `AsetRepositoryWriter`, dan `AturanDenda`/`LayananDenda`. Saya juga menambah FR-1 (ubah `PUT /api/aset/{kode}`, cari `GET /api/aset?kata=&jenis=`) dan FR-7 (`GET /api/laporan/peminjaman-per-periode`), `api/Dockerfile`, `.dockerignore`, `docker-compose.yml` (db + api), sinkronisasi UML/asumsi/laporan, serta tes integrasi API dan DAO otomatis.

## Keputusan desain
- Repository API aset memakai JDBC lewat DAO core agar tidak ada SQL di controller/service dan kontrak `AsetRepository` tetap sama.
- Validasi bentrok/kuota/batas durasi peminjaman dilakukan di service dengan `JadwalPeminjaman` (domain) dan data aktif dari repository/DAO; transisi status memakai `Peminjaman.ubahStatus()` agar state machine tetap jadi sumber kebenaran.
- Endpoint peminjaman memakai aksi POST (`POST /api/peminjaman`, `/setujui`, `/tolak`, `/batalkan`, `/pinjam`, `/kembalikan`) karena transisi status adalah aksi domain, bukan update bebas.
- Konfigurasi DB dibaca dari env (`DB_URL/DB_USER/DB_PASSWORD`) lewat `DataConfig`; bila `DB_URL` kosong, repository memakai cadangan memori agar `.\scripts\uji.ps1` tetap hijau tanpa PostgreSQL, sedangkan `app.db.reset-on-start=true` pada profil test membersihkan tabel sebelum tiap konteks Spring.
- Detail keputusan ambigu dicatat di `docs/asumsi.md` (A-01 s.d. A-07, A-08 s.d. A-10), masing-masing dengan tes pembuktian; status jujur FR-1 s.d. FR-7 ada di `docs/laporan-minggu-14.md`.

## Kendala
- File Java yang digenerate sempat ber-encoding BOM sehingga compile gagal; diperbaiki dengan menulis ulang UTF-8 tanpa BOM.
- `JdbcPeminjamanRepository` awalnya memuat SQL sendiri; dipindahkan seluruhnya ke `JdbcPeminjamanDAO` di core dan dijaga oleh tes `controllerDanServiceTidakBerisiSql` + `JdbcPeminjamanDAOTest`.
- `AsetRepository` API tidak punya method update, sementara peminjaman/pengembalian perlu mengubah status aset; solusinya menambah `AsetRepositoryWriter` yang diimplementasikan `JdbcAsetRepository` memakai `AsetDAO.perbarui()`.
- Tes DAO baru sempat menghapus seed `peminjam` (`P-01`) sehingga `Minggu11DaoTest` gagal FK; diperbaiki dengan hanya menghapus peminjam milik tes tersebut.
- Komposisi perlu dijalankan dari nol tanpa `.env`; `docker-compose.yml` memberi default `DB_PASSWORD=asetpinjam` yang sama untuk `db` dan `api`, sedangkan `.env.example` memakai `ganti-di-lokal` yang juga dibaca kedua service bila disalin ke `.env`.

## Penggunaan AI
- Alat yang dipakai: OpenCode (agent AI).
- Bagian yang dibantu AI: perancangan struktur integrasi, pemindahan SQL ke DAO core, pembuatan kelas JDBC repository/config/service/controller peminjaman, Dockerfile/docker-compose/.dockerignore, pembaruan asumsi/UML/laporan/catatan, serta tes integrasi API dan DAO.
- Prompt utama: "Kerjakan tugas Minggu 14 (Integrasi Individu) pada proyek Aset-Pinjam ini sesuai docs/minggu-14.md..." (minta baca file acuan, implementasi JDBC/endpoint peminjaman/docker/UML/asumsi/laporan, dan verifikasi).
- Yang saya ubah atau tolak dari saran AI, dan alasannya: saya memperbaiki masalah encoding BOM, memindahkan SQL dari repository API ke DAO core agar memenuhi aturan dosen ("DAO satu-satunya tempat SQL"), menambah cadangan memori agar uji tanpa DB tetap hijau, dan menyesuaikan konfigurasi DB/reset test agar cocok dengan cara kerja `Koneksi`/CI. Saya juga melengkapi FR-1 (ubah/cari) dan FR-7 (per periode) serta mencatat secara jujur bagian FR-4/FR-5/FR-6 yang belum penuh.
- Satu hal yang saya pahami lebih baik sekarang: integrasi lapisan lebih mudah dijaga kalau controller tetap tipis, SQL terpusat di DAO, dan aturan domain (state machine/bentrok/kuota) tetap dipanggil dari service, bukan ditulis ulang sebagai query atau logika di controller.
