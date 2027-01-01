# Laporan Minggu 14: Integrasi Individu

1. **Tujuan dan ruang lingkup**: Menyambungkan seluruh lapisan (`controller -> service -> repository -> DAO -> PostgreSQL`) agar sistem Aset-Pinjam berjalan dari nol dengan `docker compose up`. Lingkup: implementasi JDBC `AsetRepository` memakai DAO core, endpoint peminjaman lengkap (ajukan/setujui/tolak/batalkan/pinjam/kembalikan), FR-1 (ubah/cari aset) dan FR-7 (laporan per periode), `api/Dockerfile` + `docker-compose.yml`, `.dockerignore`, sinkronisasi UML, asumsi, dan pengujian integrasi otomatis.

2. **Desain**: Seluruh SQL dipusatkan di paket `core/.../dao` (`JdbcAsetDAO`, `JdbcPeminjamanDAO` yang diperluas dengan `semua`, `aktifUntukAset`, `hitungLaptopAktif`, `peminjamAda`, `simpanPeminjamJikaBaru`). Lapisan api hanya berisi orkestrasi: controller tipis menerima DTO, service menjalankan aturan domain (`JadwalPeminjaman`, state machine `Peminjaman.ubahStatus`, `LayananDenda` + `AturanDenda`), repository membungkus DAO. `AsetRepositoryWriter` ditambahkan di api agar service dapat menyinkronkan status aset tanpa menaruh SQL di service/controller. `DataConfig` membaca `DB_URL/DB_USER/DB_PASSWORD`; bila `DB_URL` tidak ada, `JdbcAsetRepository` dan `JdbcPeminjamanRepository` memakai cadangan memori sehingga uji minggu 12–13 tetap hijau tanpa PostgreSQL. Diagram: `docs/uml/class-diagram.puml|mmd`, `sequence-diagram.puml|mmd`, `sequence-integrasi.puml|mmd`.

3. **Hasil**:
   - `.\scripts\uji.ps1 -Minggu 14` **tanpa DB**: core 100 tes (12 diskip karena `@EnabledIfEnvironmentVariable("DB_URL")`), api 38 tes, `BUILD SUCCESS`, `EXIT=0`.
   - `.\scripts\uji.ps1 -Minggu 14` **dengan PostgreSQL** (`DB_URL` aktif): core 100 tes (termasuk `Minggu11DaoTest` 10 tes dan `JdbcPeminjamanDAOTest` 2 tes, 0 diskip), api 38 tes (termasuk 8 tes `Minggu14IntegrasiApiTest`), `BUILD SUCCESS`, `EXIT=0`.
   - Tes pembuktian asumsi berada di `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/` (`BatasBentrokTest`, `KeterlambatanDendaTest`, `AsumsiPeminjamanTest`, `KeputusanKuotaJadwalTest`, `FactoryStrategyTest`, `DendaProgresifTierTest`, `JdbcPeminjamanDAOTest`) dan `api/src/test/java/id/ac/upb/asetpinjam/api/Minggu14IntegrasiApiTest.java`.
   - `docker compose up --build` dari nol: tervalidasi membangun image multi-stage, menunggu `pg_isready`, menjalankan `db` + `api`, dan lolos *smoke test* HTTP (lihat bagian 5).

4. **Pemenuhan FR-1 s.d. FR-7 (status jujur)**:

   | FR | Status | Bukti / catatan |
   |---|---|---|
   | FR-1 Kelola aset (tambah, ubah, hapus, cari) | **Terpenuhi** | `POST /api/aset`, `GET /api/aset?kata=&jenis=`, `GET /api/aset/halaman`, `GET /api/aset/{kode}`, `PUT /api/aset/{kode}`, `DELETE /api/aset/{kode}`. Kode, status, dan kondisi dipertahankan saat ubah. |
   | FR-2 Ajukan peminjaman | **Terpenuhi** | `POST /api/peminjaman` -> 201 `DIAJUKAN`; `GET /api/peminjaman/{id}`. |
   | FR-3 Validasi pengajuan | **Terpenuhi** | Bentrok jadwal (`JadwalPeminjaman.bentrok`, interval `[mulai, selesai)`), kuota laptop (`Varian.aktif().kuotaLaptop`, diperiksa ulang saat setujui), batas durasi ruang (`Varian.aktif().batasDurasiJam`). |
   | FR-4 Persetujuan sesuai jenis aset | **Terpenuhi sebagian** | `POST /api/peminjaman/{id}/setujui` dan `/tolak` memvalidasi ulang kelaikan aset, bentrok, kuota, dan durasi ruang. **Belum ada** otorisasi peran/approval berjenjang per jenis aset (tidak ada model user/role di spesifikasi). |
   | FR-5 Serah terima & pengembalian | **Terpenuhi sebagian** | `POST .../pinjam` (`DISETUJUI -> DIPINJAM`, status aset `DIPINJAM`) dan `POST .../kembalikan` (`-> TERLAMBAT` bila telat, lalu `DIKEMBALIKAN`, status aset `TERSEDIA`). **Belum ada** pencatatan kondisi aset saat kembali / penanganan rusak berat (A-04: dicatat manual di luar sistem). |
   | FR-6 Denda dengan aturan yang bisa diganti | **Terpenuhi sebagian** | `AturanDenda` disuntikkan lewat `DataConfig.aturanDenda()` (`DendaFlat` aktif; `DendaProgresif` tersedia dan diuji), `LayananDenda.hitung(...)` dipanggil saat kembalikan dan hasilnya ada di field `denda`. **Belum disimpan** ke tabel/kolom denda permanen (skema dosen tidak punya kolom denda). |
   | FR-7 Laporan per periode dan per jenis | **Terpenuhi** | `GET /api/laporan/aset-per-jenis` dan `GET /api/laporan/peminjaman-per-periode?mulai=&selesai=` (total, `perStatus`, `perJenisAset`, dibuat dengan stream). **Belum ada** ekspor berkas CSV/PDF. |

5. **Keputusan dan asumsi**: Rincian A-01 s.d. A-07 (tujuh aturan ambigu) dan A-08 s.d. A-10 di `docs/asumsi.md`. Pokoknya: bentrok interval setengah terbuka, keterlambatan dibulatkan ke hari kalender, kuota hanya `DISETUJUI`/`DIPINJAM`, `DITOLAK`/`DIBATALKAN` membebaskan jadwal, state machine dipertahankan, atribut kondisional divalidasi factory/domain menjadi 400 `pesan`.

6. **Kendala dan solusi**:
   - **BOM/encoding file Java saat generate**: file baru sempat mengandung BOM UTF-8 sehingga `javac` gagal (`illegal character: '\ufeff'`). Solusi: menulis ulang seluruh file Java sebagai UTF-8 tanpa BOM.
   - **SQL mulai menyebar ke repository API**: `JdbcPeminjamanRepository` awalnya memuat query SQL sendiri, melanggar aturan "DAO core satu-satunya tempat SQL". Solusi: menambah method pada `JdbcPeminjamanDAO` di core (`semua`, `aktifUntukAset`, `hitungLaptopAktif`, `peminjamAda`, `simpanPeminjamJikaBaru`) dan membuat repository API hanya meneruskan panggilan; ditambah tes otomatis `controllerDanServiceTidakBerisiSql` serta `JdbcPeminjamanDAOTest`.
   - **Kontrak koneksi core vs kebutuhan tes Spring & DB kosong**: `Koneksi` membaca env, sementara tes butuh data bersih dan cadangan tanpa DB. Solusi: `DataConfig` membaca env/property, `DatabaseReset` (hanya pada profil tes) membersihkan tabel, dan cadangan memori aktif bila `DB_URL` kosong.
   - **Tes DAO baru menghapus seed `peminjam`**: `JdbcPeminjamanDAOTest` awalnya menghapus seluruh tabel `peminjam`, sehingga `Minggu11DaoTest` gagal karena FK `P-01` hilang. Solusi: menghapus hanya baris `P-DAO` milik tes itu, mempertahankan seed `P-01`.
   - **Sinkronisasi status aset tanpa update di `AsetRepository`**: kontrak dosen hanya menyediakan simpan/cari/semua/hapus. Solusi: menambah `AsetRepositoryWriter` yang diimplementasikan `JdbcAsetRepository` lewat `AsetDAO.perbarui(...)`; `AsetService` dan `PeminjamanService` memanggil antarmuka tersebut, bukan DAO/SQL langsung.
   - **Urutan tes Spring & state DB antar metode**: `@DirtiesContext(BEFORE_EACH_TEST_METHOD)` pada `Minggu14IntegrasiApiTest` menjamin konteks baru dan reset data sebelum tiap tes, baik memakai JDBC maupun cadangan memori.

7. **Refleksi**: Bila mengulang, saya akan merancang kontrak `AsetRepositoryWriter` dan method DAO pembaca jadwal sejak Minggu 11, serta menambah kolom `kondisi_saat_kembali`/`denda` di skema sejak awal agar FR-5 dan FR-6 dapat tercatat permanen di PostgreSQL (bukan hanya dikembalikan di respons), dan endpoint peminjaman langsung memiliki tes integrasi otomatis sejak pertama kali dibuat.
