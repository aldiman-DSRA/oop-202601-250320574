# Asumsi dan Keputusan Desain

Isi bagian ini sendiri. Satu entri per keputusan. Dinilai dari kejelasan alasan dan konsistensi dengan kode dan tes Anda,
bukan dari jawaban "benar".

Format tiap entri:

```
## A-NN: judul singkat
- Pertanyaan: ...
- Keputusan: ...
- Alasan: ...
- Dampak ke kode: ... (kelas/metode)
- Tes yang membuktikan: ... (nama tes di folder mahasiswa/)
```

## Aturan ambigu dari docs/aturan-bisnis.md

Salin setiap pertanyaan ambigu (nomor 1 sampai 7) ke sini dan jawab. Contoh:

## A-01: batas waktu bentrok
- Pertanyaan: 09:00-11:00 dan 11:00-13:00 pada aset yang sama bentrok atau tidak?
- Keputusan: Tidak bentrok (peminjaman berurutan / *back-to-back* diperbolehkan).
- Alasan: Rentang waktu peminjaman dimodelkan sebagai interval waktu setengah terbuka `[mulai, selesai)`. Waktu selesai (pukul 11:00) merupakan batas akhir penggunaan dan momen serah terima aset, sehingga aset langsung tersedia untuk digunakan oleh peminjam berikutnya mulai pukul 11:00. Keputusan ini memaksimalkan efisiensi dan utilisasi aset tanpa menimbulkan jeda waktu kosong (*idle time*). Dua peminjaman hanya bentrok jika benar-benar tumpang tindih waktu: `baru.mulai < existing.selesai && baru.selesai > existing.mulai`.
- Dampak ke kode: Kelas `id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman` pada metode `bentrok(Peminjaman baru)` menggunakan kondisi: `baru.getMulai().isBefore(existing.getSelesai()) && baru.getSelesai().isAfter(existing.getMulai())`. Bila `baru.getMulai().isEqual(existing.getSelesai())` atau `baru.getSelesai().isEqual(existing.getMulai())`, hasilnya adalah `false`.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.BatasBentrokTest.selesaiSamaDenganMulai` dan `id.ac.upb.asetpinjam.mahasiswa.BatasBentrokTest.mulaiSamaDenganSelesaiPeminjamanSetelahnya`

## A-02: perhitungan keterlambatan 1 menit / 25 jam
- Pertanyaan: Bagaimana denda dihitung bila terlambat 1 menit atau 25 jam? (Sistem hanya mengenal hari bulat pada `hitungDenda`.)
- Keputusan: Keterlambatan dibulatkan ke **hari kalender terlambat** dengan aturan: jika waktu kembali masih <= waktu selesai maka 0 hari; jika lewat waktu selesai tetapi masih pada hari kalender yang sama maka dihitung 1 hari; jika melewati hari kalender maka dihitung selisih hari kalender (`ChronoUnit.DAYS` antara tanggal selesai dan tanggal kembali), minimal 1 hari saat sudah lewat waktu selesai.
- Alasan: Sistem denda menerima input hari bulat (`hitungDenda(int hariTerlambat)`), sehingga keterlambatan parsial harus dipetakan ke hari. Menghitung 1 menit terlambat sebagai 1 hari menjaga disinsentif keterlambatan dan mudah dijelaskan; 25 jam berarti sudah melewati 1 hari kalender penuh sehingga dihitung 1 hari (atau lebih sesuai tanggal kalender). Keputusan ini deterministik dan tidak tergantung jam kerja.
- Dampak ke kode: `id.ac.upb.asetpinjam.api.peminjaman.PeminjamanService.hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali)` dipakai saat endpoint `kembalikan`.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.KeterlambatanDendaTest.terlambatSatuMenitDihitungSatuHari`, `terlambat25JamDihitungSatuHari`, `tepatWaktuTidakDenda`

## A-03: peminjam meminjam aset yang sama dua kali pada hari yang sama
- Pertanyaan: Bolehkah satu peminjam meminjam aset yang sama dua kali pada hari yang sama?
- Keputusan: **Boleh, asalkan rentang waktunya tidak bentrok**. Sistem tidak menambah larangan khusus "hari yang sama"; yang berlaku adalah aturan bentrok jadwal pada aset yang sama (A-01) dan validasi waktu selesai > mulai.
- Alasan: Larangan berbasis "hari yang sama" bersifat ambigu untuk peminjaman lintas jam. Aturan bentrok yang sudah ada sudah cukup mencegah konflik nyata (dua pemakaian tumpang tindih). Dengan demikian peminjam bisa meminjam aset sama pada pagi dan sore hari jika ada jeda dan tidak bentrok.
- Dampak ke kode: Tidak ada pengecekan khusus hari-sama di `JadwalPeminjaman.ajukan(...)` maupun `PeminjamanService.ajukan(...)`; validasi mengandalkan `bentrok(...)`.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.AsumsiPeminjamanTest.asetSamaHariYangSamaBolehJikaTidakBentrok`, `asetSamaHariYangSamaDitolakJikaBentrok`

## A-04: kondisi aset lebih buruk saat kembali tanpa saksi
- Pertanyaan: Siapa menanggung biaya bila kondisi aset saat kembali lebih buruk dan tidak ada saksi?
- Keputusan: Pada sistem ini **status/kondisi aset tidak otomatis diubah saat pengembalian** dan tidak ada biaya kerusakan otomatis; pengembalian hanya mencatat status peminjaman menjadi `DIKEMBALIKAN` (atau via `TERLAMBAT`) dan mengembalikan status aset menjadi `TERSEDIA`. Sengketa kerusakan tanpa saksi dicatat sebagai proses manual di luar sistem (tidak dibebankan otomatis).
- Alasan: Model domain saat ini belum memiliki entitas bukti serah-terima, foto, berita acara, atau biaya kerusakan. Membebankan biaya otomatis tanpa bukti berisiko tidak adil. Keputusan paling aman adalah tidak mengubah kondisi otomatis dan menyerahkan penanganan ke petugas/admin secara manual.
- Dampak ke kode: `PeminjamanService.kembalikan(...)` hanya mengubah status peminjaman dan mengembalikan status aset ke `TERSEDIA`; tidak memodifikasi `kondisi`. Endpoint tidak menerima parameter kondisi/biaya kerusakan.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.AsumsiPeminjamanTest.kembalikanTidakMengubahKondisiAset`

## A-05: pengajuan disetujui lalu aset rusak sebelum serah terima
- Pertanyaan: Apa yang terjadi pada pengajuan yang sudah disetujui bila aset dinyatakan rusak sebelum serah terima?
- Keputusan: Pengajuan yang sudah `DISETUJUI` **harus dibatalkan** (transisi `DISETUJUI -> DIBATALKAN`) sebelum/dan tidak boleh dipinjamkan. Jika aset sudah ditandai rusak (`kondisi = RUSAK_BERAT` atau status tidak tersedia), pengajuan baru ditolak oleh pemeriksaan `bisaDipinjam()`.
- Alasan: Aturan pasti menyatakan aset boleh dipinjam hanya jika status TERSEDIA dan kondisi bukan RUSAK_BERAT. Untuk peminjaman yang telanjur disetujui, pembatalan adalah transisi sah menurut state machine dan mencegah serah terima aset bermasalah.
- Dampak ke kode: `Peminjaman.ubahStatus(...)` mengizinkan `DISETUJUI -> DIBATALKAN`. `PeminjamanService.ajukan(...)` menolak aset yang `!aset.bisaDipinjam()`. Endpoint `POST /api/peminjaman/{id}/batalkan` memanggil `PeminjamanService.batalkan(...)` dan membebaskan jadwal (A-07).
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.AsumsiPeminjamanTest.pengajuanDisetujuiDapatDibatalkanSaatAsetRusak`, `asetRusakBeratTidakBisaDiajukan`, dan `api/.../Minggu14IntegrasiApiTest.transisiStatusTidakSahDanIdTidakDitemukanMengembalikanKesalahanApi`

## A-06: pembatalan mendadak dan DIAJUKAN langsung DIBATALKAN
- Pertanyaan: Apakah pembatalan mendadak (kurang dari 1 jam sebelum mulai) dikenai sanksi? Bolehkah DIAJUKAN langsung DIBATALKAN?
- Keputusan: Sistem **tidak mengenakan sanksi otomatis** untuk pembatalan mendadak. Selain itu, `DIAJUKAN` **tidak bisa langsung** menjadi `DIBATALKAN` karena transisi sah dari `DIAJUKAN` hanya ke `DISETUJUI` atau `DITOLAK`; pembatalan hanya sah setelah `DISETUJUI`.
- Alasan: Aturan pasti state machine sudah eksplisit dan tidak memuat transisi `DIAJUKAN -> DIBATALKAN`. Menambah sanksi otomatis butuh kebijakan kampus dan data tambahan; untuk menjaga konsistensi, sistem hanya menegakkan state machine yang ada.
- Dampak ke kode: `Peminjaman.ubahStatus(...)` (state machine) menolak `DIAJUKAN -> DIBATALKAN` dengan `StatusTidakSahException`. Tidak ada perhitungan sanksi pembatalan di service.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.AsumsiPeminjamanTest.diajukanTidakBisaLangsungDibatalkan`, `disetujuiBisaDibatalkanMeskiMendadakTanpaSanksiOtomatis`, dan `api/.../Minggu14IntegrasiApiTest.transisiStatusTidakSahDanIdTidakDitemukanMengembalikanKesalahanApi`

## A-07: status DIAJUKAN pada kuota dan status akhir pada jadwal
- Pertanyaan: Apakah peminjaman berstatus DITOLAK atau DIBATALKAN masih menempati jadwal? Apakah DIAJUKAN dihitung dalam kuota laptop?
- Keputusan: DITOLAK dan DIBATALKAN **tidak** menempati jadwal, sehingga rentang waktunya boleh dipakai pengajuan lain. DIAJUKAN **tidak** dihitung dalam kuota laptop, kuota hanya diisi oleh status DISETUJUI dan DIPINJAM. Pengajuan DIAJUKAN tetap menempati jadwal sampai disetujui atau ditolak.
- Alasan: Status DITOLAK berarti pengajuan tidak pernah dilaksanakan, sedangkan DIBATALKAN berarti peminjaman sudah dihentikan sebelum dipakai. Mempertahankan keduanya dalam jadwal hanya akan menghalangi peminjam lain memakai aset yang sebenarnya kosong. Sebaliknya, DIAJUKAN masih merupakan permintaan aktif yang menunggu keputusan, jadi waktunya harus dikunci agar tidak muncul dua pengajuan bentrok; tetapi belum ada laptop yang benar-benar dipegang, sehingga tidak boleh menghabiskan kuota. Ini konsisten dengan aturan pasti yang membatasi kuota hanya pada status DISETUJUI dan DIPINJAM.
- Dampak ke kode: `id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman.bentrok(Peminjaman)` melewati peminjaman berstatus DITOLAK atau DIBATALKAN. `id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman.ajukan(Peminjaman)` memeriksa bentrok lebih dulu, lalu menghitung laptop milik peminjam yang sama hanya pada status DISETUJUI atau DIPINJAM sebelum menambahkan data.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.KeputusanKuotaJadwalTest.diajukanTidakDihitungDalamKuota`, `dipinjamMasihDihitungDalamKuota`, `dibatalkanMembebaskanKuota`, `ditolakTidakMenempatiJadwal`, `dibatalkanTidakMenempatiJadwal`, `diajukanMasihMenempatiJadwal`, dan `kuotaPenuhTidakMenambahJadwal`.

## Asumsi lain

Tambahkan di sini keputusan lain yang Anda ambil: rumus denda progresif, perubahan skema database, format error API, dan seterusnya.

## A-08: Rumus denda progresif keterlambatan
- Pertanyaan: Bagaimana formula perhitungan denda progresif yang adil dan memberikan disinsentif bagi keterlambatan yang makin lama?
- Keputusan: Denda progresif dihitung bertingkat (tiered penalty) berdasarkan denda flat dasar ditambah surcharge keterlambatan:
  - Hari 0: Rp 0 (tidak ada denda).
  - Hari 1 s.d. 7 (keterlambatan ringan / masa toleransi awal): denda sama dengan denda flat normal (100% dari tarif harian dasar aset).
  - Hari 8 s.d. 14 (keterlambatan sedang): denda flat ditambah surcharge 50% dari tarif harian dasar aset per hari untuk hari ke-8 s.d. 14.
  - Hari 15 ke atas (keterlambatan berat): akumulasi surcharge minggu sebelumnya ditambah surcharge 100% dari tarif harian dasar aset per hari untuk hari ke-15 dan seterusnya.
- Alasan: Struktur tier memberikan disinsentif finansial yang bertahap makin berat seiring lamanya peminjam menahan aset universitas. Aturan ini memenuhi seluruh kriteria wajib:
  1. Hari 0 menghasilkan denda 0.
  2. Nilai denda tidak pernah lebih murah dari DendaFlat (`progresif >= flat`).
  3. Nilai denda monoton naik (tidak pernah turun saat hari bertambah).
  4. Pada hari ke-30 nilainya dipastikan lebih mahal daripada DendaFlat.
- Dampak ke kode: Kelas `id.ac.upb.asetpinjam.denda.DendaProgresif` pada method `hitung(Aset aset, int hariTerlambat)`.
- Tes yang membuktikan: `id.ac.upb.asetpinjam.mahasiswa.DendaProgresifTierTest.tigaTierSesuaiRumusDanMonotonNaik` (dan `Minggu05AbstraksiTest.dendaProgresifMemenuhiSyaratMinimal`).

## A-09: Integrasi API peminjaman, batas durasi, dan penyimpanan
- Pertanyaan: Bagaimana bentuk endpoint peminjaman, batas durasi (FR-3), dan cara integrasi DAO/JDBC di API tanpa melanggar kontrak?
- Keputusan: Endpoint peminjaman di `/api/peminjaman`: `POST /api/peminjaman` (ajukan), `GET /api/peminjaman/{id}` (lihat), `POST /api/peminjaman/{id}/setujui`, `POST /api/peminjaman/{id}/tolak`, `POST /api/peminjaman/{id}/batalkan`, `POST /api/peminjaman/{id}/pinjam`, `POST /api/peminjaman/{id}/kembalikan`. Batas durasi ruang (FR-3) ditegakkan saat ajukan: durasi ruang tidak boleh melebihi `Varian.aktif().batasDurasiJam` jam. Repository API JDBC (`JdbcAsetRepository`, `JdbcPeminjamanRepository`) membungkus `AsetDAO` dan `JdbcPeminjamanDAO` dari core; **seluruh SQL hanya ada di paket `core/.../dao`**. `PeminjamanService` memakai `JadwalPeminjaman`, `AturanDenda` lewat `LayananDenda`, dan `AsetRepositoryWriter` (implementasi `JdbcAsetRepository`) untuk menyinkronkan status aset. Bila `DB_URL` tidak diatur, repository memakai cadangan memori agar suite tanpa PostgreSQL tetap hijau.
- Alasan: Path berbasis resource sederhana dan konsisten dengan gaya `/api/aset`. POST untuk transisi aksi memudahkan karena transisi bukan sekadar update field bebas. Memusatkan SQL di DAO core menjaga lapisan `controller -> service -> repository/DAO` dan mencegah duplikasi query bisnis.
- Dampak ke kode: Paket `id.ac.upb.asetpinjam.api.peminjaman.*`, `AsetRepositoryWriter`, `JdbcPeminjamanDAO` (core), `DataConfig`, `GlobalExceptionHandler`, `docker-compose.yml`, `api/Dockerfile`.
- Tes yang membuktikan: `api/src/test/java/id/ac/upb/asetpinjam/api/Minggu14IntegrasiApiTest` (8 tes: alur lengkap, denda keterlambatan, bentrok & batas durasi ruang, kuota saat persetujuan, state machine & 404, FR-1 ubah/cari, FR-7 laporan periode, dan pemeriksaan tanpa SQL di controller/service) serta `core/src/test/java/id/ac/upb/asetpinjam/mahasiswa/JdbcPeminjamanDAOTest`.

## A-10: validasi atribut yang bergantung pada jenis di AsetRequest
- Pertanyaan: Anotasi validasi Jakarta mana yang dipakai untuk atribut yang bergantung pada jenis (`kapasitas`, `spesifikasi`, `nomorInventaris`, `laboratorium`, `tingkatRisiko`)?
- Keputusan: **Tidak ada anotasi `@NotNull`/`@NotBlank` pada field kondisional** di `AsetRequest`. Hanya `jenis` (`@NotNull`), `kode` dan `nama` (`@NotBlank`) yang divalidasi di level request dengan Bean Validation. Atribut per-jenis divalidasi oleh `AsetFactory.buat(...)` dan model domain, yang melempar `IllegalArgumentException`.
- Alasan: Kewajiban atribut berubah sesuai nilai `jenis` (mis. `kapasitas` hanya wajib untuk `RUANG`, `spesifikasi` + `nomorInventaris` hanya untuk `LAPTOP`). Memberi `@NotNull` pada field tersebut akan menolak jenis lain. Menyerahkan aturan kondisional ke factory menjaga satu sumber kebenaran dengan aturan domain (mis. kapasitas negatif) dan memetakan pelanggarannya ke HTTP 400 berbentuk `KesalahanApi` dengan `pesan`, bukan `kesalahan` per field.
- Dampak ke kode: `id.ac.upb.asetpinjam.api.aset.AsetRequest` (anotasi statis), `AsetService.atributDari(...)` (pemetaan per jenis), `AsetFactory.buat(...)` (validasi domain), dan `GlobalExceptionHandler.argumenTidakValid(...)` (400 + `pesan`). Selain itu `GlobalExceptionHandler.jsonTidakTerbaca(...)` memetakan nilai enum `jenis` yang tidak dikenal ke 400 + `kesalahan.jenis`.
- Tes yang membuktikan: `Minggu13LanjutanApiTest.kodeKosongDitolakDenganPesanPerField`, `jenisKosongDitolakDenganPesanPerField`, `aturanDomainYangDilanggarMenjadi400`, `Minggu13PerbaikanApiTest.jenisEnumTidakDikenalDipetakanKeKesalahanPerField`, dan `GlobalExceptionHandlerTest`.

