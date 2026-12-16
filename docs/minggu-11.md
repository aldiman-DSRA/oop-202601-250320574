# Minggu 11: Persistensi Data (DAO dan JDBC)

Bobot: Laporan 2%, Praktikum 3%.

## Tujuan

- Memisahkan akses data dari logika bisnis dengan pola DAO.
- Mengakses PostgreSQL dengan JDBC secara aman.

## Yang dikerjakan

- Implementasikan `core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcAsetDAO.java`.
- Implementasikan `core/src/main/java/id/ac/upb/asetpinjam/dao/JdbcPeminjamanDAO.java`.
- Siapkan database lokal:
  1. Salin `.env.example` menjadi `.env`, lalu isi `DB_PASSWORD`.
  2. Jalankan `docker compose up -d`.
  3. Atur variabel lingkungan `DB_URL`, `DB_USER`, dan `DB_PASSWORD` di terminal.

## Aturan pasti (dipakai tes)

- Wajib menggunakan `PreparedStatement`; dilarang menggabung string SQL dengan input.
- Gunakan *try-with-resources* untuk resource JDBC.
- Bungkus `SQLException` menjadi `DataAksesException`.
- `simpan(...)` untuk kode yang sudah ada harus melempar `DataAksesException`.
- Pembuatan objek dari baris database harus memakai `AsetFactory`.
- Tidak boleh ada SQL di luar kelas DAO.

## Keputusan Anda

- Tentukan cara memetakan hierarki aset ke satu tabel `aset` (skema dasar sudah disediakan di `sql/schema.sql`; boleh diubah, tetapi catat di `docs/asumsi.md`).

## Tes

- Tes: `core/src/test/java/id/ac/upb/asetpinjam/Minggu11DaoTest.java`.
- Tes membutuhkan database dan akan dilewati bila `DB_URL` tidak diatur.
- Jalankan: `bash scripts/uji.sh` (atau `.\scripts\uji.ps1` di PowerShell).

## Pengumpulan

- Commit dengan format `minggu-11: ringkasan`.
- Isi `catatan/minggu-11.md` dari `catatan/_template.md`, termasuk bagian **Penggunaan AI**.
- Bukti penilaian: CI hijau pada commit terakhir sebelum tenggat.
