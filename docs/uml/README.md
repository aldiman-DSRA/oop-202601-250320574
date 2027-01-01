# Diagram UML (minggu 6, diperbarui minggu 14)

Letakkan berkas Anda di folder ini. Alat bebas (draw.io, PlantUML, Mermaid, StarUML). Sertakan **sumber** (`.drawio`, `.puml`, `.mmd`)
dan gambar (`.png` atau `.svg`) bila alat Anda menghasilkannya.

Nama berkas wajib diawali:

| Awalan nama | Isi |
|---|---|
| `class` | Class Diagram: atribut dan method dengan tipe dan visibility, relasi dengan multiplicity, nama paket |
| `sequence` | Sequence Diagram pengajuan peminjaman: skenario sukses dan skenario bentrok, memakai fragmen `alt` |
| `solid.md` | Penjelasan minimal dua prinsip SOLID yang terlihat di kode Anda (nama kelas dan alasan), minimal 300 karakter |

Tes minggu 6 hanya memeriksa keberadaan berkas. Kualitas dinilai dengan rubrik di `docs/minggu-06.md`.
Hapus berkas `README.md` ini bila mau; tes tidak membutuhkannya.

## Pembaruan Minggu 14

- `class-diagram.puml` / `class-diagram.mmd`: seluruh lapisan akhir (`controller -> service -> repository -> DAO -> PostgreSQL`), termasuk `JdbcAsetRepository`, `AsetRepositoryWriter`, `JdbcPeminjamanDAO`, `PeminjamanService`, dan `LaporanController`.
- `sequence-diagram.puml` / `sequence-diagram.mmd`: skenario `JadwalPeminjaman.ajukan` (sukses dan bentrok).
- `sequence-integrasi.puml` / `sequence-integrasi.mmd`: alur HTTP `POST /api/peminjaman` lintas lapisan hingga PostgreSQL.
- `solid.md`: prinsip SOLID yang terlihat di kode akhir.
