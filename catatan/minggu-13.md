# Catatan Minggu 13: REST API Lanjutan dan Modern OOP

## Yang saya kerjakan
- Menambahkan validasi Jakarta Bean Validation pada `AsetRequest` (`@NotNull` untuk `jenis`, `@NotBlank` untuk `kode` dan `nama`) dan mengaktifkannya di controller dengan `@Valid` pada `@RequestBody`.
- Memastikan `GlobalExceptionHandler` memetakan error ke bentuk `KesalahanApi` yang seragam: `MethodArgumentNotValidException` -> 400 dengan `kesalahan` per field, `IllegalArgumentException` (aturan domain/factory) -> 400 dengan `pesan`, `AsetSudahAdaException` -> 409, `AsetTidakDitemukanException` -> 404.
- Mengimplementasikan `LaporanController.asetPerJenis()` menggunakan stream (`repository.semua().stream().collect(Collectors.groupingBy(..., Collectors.counting()))`) sehingga hasilnya berupa jumlah aset per jenis.
- Menambahkan kelas generik `Halaman<T>` (`api/common/Halaman.java`) sebagai pembungkus hasil daftar/paginasi sederhana.

## Keputusan desain
- Untuk atribut yang bergantung pada jenis (mis. `kapasitas` untuk RUANG, `spesifikasi/nomorInventaris` untuk LAPTOP), saya **tidak** memaksakan anotasi kondisional di `AsetRequest`. Field yang selalu wajib divalidasi dengan anotasi Jakarta (`@NotNull`/`@NotBlank`); atribut spesifik-jenis divalidasi oleh `AsetFactory`/model domain yang melempar `IllegalArgumentException`. Alasan: aturan ini bergantung pada nilai `jenis` (kondisional), sehingga menaruhnya di factory/domain menjaga satu sumber kebenaran dan tetap menghasilkan respons 400 dengan `pesan` sesuai kontrak tes.
- `Halaman<T>` dibuat generik agar struktur respons daftar (items, halaman, ukuran, total) bisa dipakai ulang untuk tipe data apa pun tanpa duplikasi kode; tipe item diparameterisasi dengan `T`.

## Kendala
- Saat membuat file `Halaman.java` lewat PowerShell here-string, file tersimpan dengan BOM UTF-8 sehingga Maven gagal compile (`illegal character: '\ufeff'`). Saya menulis ulang file dengan encoding UTF-8 tanpa BOM (`UTF8Encoding($false)`) lalu kompilasi berhasil.
- Perlu memastikan format error validasi sesuai tes (key `kesalahan.<namaField>`), sehingga handler mengumpulkan `FieldError` ke `Map<String,String>`.

## Penggunaan AI
- Alat yang dipakai: OpenCode (model opencode/big-pickle).
- Bagian yang dibantu AI: analisis tugas/tes, implementasi `AsetRequest` validasi, penyesuaian `AsetController` (`@Valid`), implementasi `LaporanController.asetPerJenis()` (stream), penambahan kelas generik `Halaman<T>`, penulisan catatan.
- Prompt utama: "pada tugas @docs/minggu-13.md kerjakan dan berikan saya ringkasan pada pekerjaan anda" (dengan isi `docs/minggu-13.md` terlampir).
- Yang saya ubah atau tolak dari saran AI, dan alasannya: tidak menambahkan constraint validasi kondisional per-jenis pada record request; dipilih validasi domain/factory agar aturan bergantung-jenis tetap satu sumber kebenaran dan sesuai kontrak error 400 `pesan`.
- Satu hal yang saya pahami lebih baik sekarang: pemisahan tanggung jawab validasi—Bean Validation cocok untuk aturan bentuk/keberadaan field yang statis, sedangkan aturan bisnis yang kondisional lebih aman dipusatkan di domain lalu dipetakan ke respons error yang seragam oleh `@RestControllerAdvice`.
