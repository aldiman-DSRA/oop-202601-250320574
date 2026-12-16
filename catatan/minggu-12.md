# Catatan Minggu 12: REST API Dasar dengan Spring Boot

## Yang saya kerjakan
Saya mengimplementasikan endpoint REST aset pada `AsetController` untuk POST, GET daftar, GET by kode, dan DELETE by kode sesuai kontrak HTTP. Logika aplikasi saya taruh di `AsetService`: memvalidasi kode duplikat, memetakan `AsetRequest` ke atribut `AsetFactory`, menyimpan/mengambil/menghapus melalui `AsetRepository`, dan melempar exception domain saat data tidak ada. Saya juga menambahkan handler di `GlobalExceptionHandler` agar `AsetTidakDitemukanException` menjadi 404 dan `AsetSudahAdaException` menjadi 409 dengan bentuk `KesalahanApi`.

## Keputusan desain
Pemetaan `AsetRequest` ke atribut `AsetFactory` dilakukan di method `atributDari(...)` di `AsetService` berdasarkan `JenisAset`: `RUANG` memakai `[kapasitas]` (Integer diubah ke `String`, `null` tetap diteruskan agar validasi factory yang menolak), `LAPTOP` memakai `[spesifikasi, nomorInventaris]`, dan `ALAT_LAB` memakai `[laboratorium, tingkatRisiko]`. Jika jenis `null`, service melempar `IllegalArgumentException` agar dipetakan ke 400. Pembuatan objek aset tetap lewat `AsetFactory` agar controller tidak memegang logika bisnis/pembuatan objek.

## Kendala
Awalnya perlu memastikan urutan atribut yang diharapkan `AsetFactory` untuk tiap jenis aset dan memastikan respons error 404/409 memakai `GlobalExceptionHandler`. Saya mengecek implementasi `AsetFactory` dan test minggu 12, lalu menjalankan tes API minggu 12 untuk memastikan kontrak endpoint terpenuhi.

## Penggunaan AI
- Alat yang dipakai: opencode (model big-pickle).
- Bagian yang dibantu AI: membaca struktur kode/test, mengimplementasikan `AsetController`, `AsetService`, `GlobalExceptionHandler`, dan menyusun catatan ini.
- Prompt utama: "kerjakan @docs/minggu-12.md" dan instruksi pengumpulan (commit format `minggu-12: ...`, isi `catatan/minggu-12.md`, bukti CI hijau).
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Saya tidak membuat objek aset langsung per subclass di service/controller; pembuatan tetap lewat `AsetFactory` sesuai aturan tugas. Saya juga tidak mengubah file yang tidak terkait (mis. `docs/minggu-11.md` yang sudah termodifikasi sebelumnya).
- Satu hal yang saya pahami lebih baik sekarang: Memisahkan controller-service-repository membuat controller fokus pada kontrak HTTP, sementara aturan aplikasi dan pemetaan exception bisa diuji/diubah tanpa mencampur detail transport.
