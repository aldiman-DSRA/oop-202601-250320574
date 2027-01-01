package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.aset.AsetRepositoryWriter;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.denda.LayananDenda;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.jadwal.JadwalPeminjaman;
import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusAset;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Minggu 14: orkestrasi alur peminjaman (FR-2 s.d. FR-6).
 * Seluruh aturan domain dipanggil dari sini; controller tetap tipis dan tidak ada SQL di sini.
 */
@Service
public class PeminjamanService {

    private final JdbcPeminjamanRepository repository;
    private final AsetRepository asetRepository;
    private final AsetRepositoryWriter asetWriter;
    private final AturanDenda aturanDenda;

    public PeminjamanService(JdbcPeminjamanRepository repository, AsetRepository asetRepository,
            AsetRepositoryWriter asetWriter, AturanDenda aturanDenda) {
        this.repository = repository;
        this.asetRepository = asetRepository;
        this.asetWriter = asetWriter;
        this.aturanDenda = aturanDenda;
    }

    /** FR-2 + FR-3: ajukan peminjaman baru dengan validasi durasi, bentrok, dan kuota. */
    public PeminjamanResponse ajukan(PeminjamanAjukanRequest req) {
        if (repository.cariById(req.id()).isPresent()) {
            throw new PeminjamanSudahAdaException(req.id());
        }
        Aset aset = asetRepository.cariByKode(req.kodeAset())
                .orElseThrow(() -> new AsetTidakDitemukanException(req.kodeAset()));
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Aset " + req.kodeAset() + " tidak bisa dipinjam (status/kondisi tidak memenuhi)");
        }
        repository.simpanPeminjamJikaBaru(req.peminjamId(), req.peminjamNama());
        Peminjam peminjam = new Peminjam(req.peminjamId(), req.peminjamNama());
        Peminjaman baru = new Peminjaman(req.id(), peminjam, aset, req.mulai(), req.selesai());

        // FR-3: batas durasi ruang menurut varian NIM
        if (aset.getJenis() == JenisAset.RUANG) {
            long menit = Duration.between(req.mulai(), req.selesai()).toMinutes();
            if (menit > (long) Varian.aktif().batasDurasiJam * 60) {
                throw new IllegalArgumentException(
                        "Durasi peminjaman ruang melebihi batas " + Varian.aktif().batasDurasiJam + " jam");
            }
        }

        validasiBentrokDanKuota(baru);
        repository.simpan(baru);
        return PeminjamanResponse.dari(baru);
    }

    /** FR-4: persetujuan; periksa ulang kondisi aset, bentrok, dan kuota sebelum transisi. */
    public PeminjamanResponse setujui(String id) {
        Peminjaman p = ambil(id);
        if (!p.getAset().bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Aset " + p.getAset().getKode() + " tidak bisa dipinjam (status/kondisi tidak memenuhi)");
        }
        validasiBentrokDanKuota(p);
        p.ubahStatus(StatusPeminjaman.DISETUJUI); // state machine: DIAJUKAN -> DISETUJUI
        repository.perbaruiStatus(id, StatusPeminjaman.DISETUJUI);
        return PeminjamanResponse.dari(p);
    }

    /** FR-4: penolakan pengajuan (DIAJUKAN -> DITOLAK), membebaskan jadwal (A-07). */
    public PeminjamanResponse tolak(String id) {
        Peminjaman p = ambil(id);
        p.ubahStatus(StatusPeminjaman.DITOLAK);
        repository.perbaruiStatus(id, StatusPeminjaman.DITOLAK);
        return PeminjamanResponse.dari(p);
    }

    /** A-05/A-06: pembatalan setelah persetujuan (DISETUJUI -> DIBATALKAN), tanpa sanksi otomatis. */
    public PeminjamanResponse batalkan(String id) {
        Peminjaman p = ambil(id);
        p.ubahStatus(StatusPeminjaman.DIBATALKAN);
        repository.perbaruiStatus(id, StatusPeminjaman.DIBATALKAN);
        return PeminjamanResponse.dari(p);
    }

    /** FR-5: serah terima (DISETUJUI -> DIPINJAM) + perbarui status aset. */
    public PeminjamanResponse pinjam(String id) {
        Peminjaman p = ambil(id);
        Aset aset = p.getAset();
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException(
                    "Aset " + aset.getKode() + " tidak bisa dipinjam (status/kondisi tidak memenuhi)");
        }
        p.ubahStatus(StatusPeminjaman.DIPINJAM);
        repository.perbaruiStatus(id, StatusPeminjaman.DIPINJAM);
        aset.setStatus(StatusAset.DIPINJAM);
        asetWriter.perbarui(aset);
        return PeminjamanResponse.dari(p);
    }

    /** FR-5 + FR-6: pengembalian, denda memakai AturanDenda yang dapat diganti, status aset TERSEDIA. */
    public PeminjamanResponse kembalikan(String id) {
        Peminjaman p = ambil(id);
        long hariTerlambat = hitungHariTerlambat(p.getSelesai(), LocalDateTime.now());
        if (hariTerlambat > 0 && p.getStatus() == StatusPeminjaman.DIPINJAM) {
            p.ubahStatus(StatusPeminjaman.TERLAMBAT);
            repository.perbaruiStatus(id, StatusPeminjaman.TERLAMBAT);
        }
        p.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        repository.perbaruiStatus(id, StatusPeminjaman.DIKEMBALIKAN);

        Aset aset = p.getAset();
        aset.setStatus(StatusAset.TERSEDIA);
        asetWriter.perbarui(aset);

        LayananDenda layanan = new LayananDenda(aturanDenda);
        long denda = layanan.hitung(aset, (int) Math.min(hariTerlambat, Integer.MAX_VALUE));
        return PeminjamanResponse.dari(p, denda);
    }

    public PeminjamanResponse cari(String id) {
        return PeminjamanResponse.dari(ambil(id));
    }

    public List<Peminjaman> semua() {
        return repository.semua();
    }

    private Peminjaman ambil(String id) {
        return repository.cariById(id).orElseThrow(() -> new PeminjamanTidakDitemukanException(id));
    }

    /** Menjalankan aturan bentrok (A-01/A-07) dan kuota laptop (#5/A-07) lewat domain JadwalPeminjaman. */
    private void validasiBentrokDanKuota(Peminjaman p) {
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        for (Peminjaman aktif : repository.aktifUntukAset(p.getAset().getKode())) {
            if (!aktif.getId().equals(p.getId())) {
                jadwal.tambah(aktif);
            }
        }
        if (jadwal.bentrok(p)) {
            throw new PeminjamanBentrokException(p.getAset().getKode());
        }
        if (p.getAset().getJenis() == JenisAset.LAPTOP) {
            long aktifLaptop = repository.hitungLaptopAktif(p.getPeminjam().id());
            if (p.getStatus() != StatusPeminjaman.DISETUJUI
                    && p.getStatus() != StatusPeminjaman.DIPINJAM) {
                aktifLaptop++; // pengajuan/serah terima ini akan menambah kuota aktif
            }
            if (aktifLaptop > Varian.aktif().kuotaLaptop) {
                throw new KuotaHabisException(p.getPeminjam().id(), Varian.aktif().kuotaLaptop);
            }
        }
    }

    /** A-02: keterlambatan dibulatkan ke hari kalender terlambat, minimal 1 hari bila lewat jam selesai. */
    static long hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali) {
        if (!waktuKembali.isAfter(selesai)) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(selesai.toLocalDate(), waktuKembali.toLocalDate());
        return Math.max(days, 1);
    }
}
