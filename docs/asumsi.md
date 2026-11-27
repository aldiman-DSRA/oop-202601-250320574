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
- Tes yang membuktikan: `id.ac.upb.asetpinjam.Minggu05AbstraksiTest.dendaProgresifMemenuhiSyaratMinimal`
