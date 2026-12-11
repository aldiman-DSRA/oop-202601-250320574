# Catatan Minggu 10: Design Pattern dan Testing

## Yang saya kerjakan
Saya mengisi `AsetFactory.buat` agar satu metode membuat Ruang, Laptop, atau AlatLab berdasarkan jenis dan atributnya. Saya juga menambahkan sembilan tes buatan sendiri untuk kontrak factory dan strategi denda. `LayananDenda` sudah menerima `AturanDenda` melalui konstruktor dan menolak nilai null.

## Tujuan dan desain
Factory memilih konstruktor aset berdasarkan `JenisAset`, memvalidasi jumlah atribut, dan menyerahkan validasi atribut khusus kepada model. `LayananDenda` bergantung pada interface `AturanDenda`, sehingga aturan flat, progresif, atau strategi lain bisa disuntikkan tanpa mengubah layanan.

## Keputusan desain
Factory memvalidasi jumlah atribut sebelum membuat objek, lalu menyerahkan validasi atribut khusus ke konstruktor model. Kapasitas diparse sebagai bilangan bulat dan risiko sebagai nama enum. Saya mengikuti A-01 dan A-07 di `docs/asumsi.md`; tes batas waktu yang sudah ada menjaga peminjaman berurutan tetap boleh.

Tes terpenting bagi saya adalah validasi jumlah dan format atribut karena mencegah aset dibuat dengan data yang salah. Tes batas waktu A-01 memastikan peminjaman berurutan tidak ditolak, sedangkan tes strategi memastikan layanan meneruskan perhitungan ke aturan yang dipilih.

## Hasil
Verifikasi Maven untuk kelompok minggu 1–10 menjalankan 77 tes dan semuanya lulus. Skrip PowerShell terhalang kebijakan eksekusi sistem, jadi saya menjalankan perintah Maven setara. Commit minggu 10 belum dibuat.

## Kendala
Masukan dari varargs memiliki dua jenis masalah: jumlahnya dapat keliru dan isi atributnya dapat gagal diparse. Saya menangani keduanya sebagai `IllegalArgumentException`, lalu membuat tes terpisah agar perilaku tersebut mudah diperiksa.

## Refleksi
Tes kecil per kontrak membantu saya menemukan kesalahan masukan lebih cepat dan menunjukkan dengan jelas bagian yang gagal. Jika mengulang, saya akan menulis tes validasi bersamaan dengan implementasi factory.

## Penggunaan AI
- Alat yang dipakai: OpenAI Codex.
- Bagian yang dibantu AI: implementasi `AsetFactory.buat`, rancangan tes `FactoryStrategyTest`, dan penyusunan catatan.
- Prompt utama: kerjakan docs/minggu-10.md.
- Yang saya ubah atau tolak dari saran AI, dan alasannya: Belum ada perubahan atau penolakan tambahan.
- Satu hal yang saya pahami lebih baik sekarang: Strategy membuat layanan denda bisa memakai aturan berbeda lewat interface, sementara factory menyatukan proses pembuatan beberapa tipe aset.
