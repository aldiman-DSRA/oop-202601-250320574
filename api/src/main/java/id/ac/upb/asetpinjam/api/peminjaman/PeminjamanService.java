package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.config.Varian;
import id.ac.upb.asetpinjam.dao.AsetDAO;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

@Service
public class PeminjamanService {

    private final JdbcPeminjamanRepository repository;
    private final AsetRepository asetRepository;
    private final AsetDAO asetDao;
    private final AturanDenda aturanDenda;

    public PeminjamanService(JdbcPeminjamanRepository repository, AsetRepository asetRepository,
            AsetDAO asetDao, AturanDenda aturanDenda) {
        this.repository = repository;
        this.asetRepository = asetRepository;
        this.asetDao = asetDao;
        this.aturanDenda = aturanDenda;
    }

    public PeminjamanResponse ajukan(PeminjamanAjukanRequest req) {
        if (repository.cariById(req.id()).isPresent()) {
            throw new PeminjamanSudahAdaException(req.id());
        }
        Aset aset = asetRepository.cariByKode(req.kodeAset())
                .orElseThrow(() -> new AsetTidakDitemukanException(req.kodeAset()));
        if (!aset.bisaDipinjam()) {
            throw new IllegalArgumentException("Aset " + req.kodeAset() + " tidak bisa dipinjam (status/kondisi tidak memenuhi)");
        }
        repository.simpanPeminjamJikaBaru(req.peminjamId(), req.peminjamNama());
        Peminjam peminjam = new Peminjam(req.peminjamId(), req.peminjamNama());
        Peminjaman baru = new Peminjaman(req.id(), peminjam, aset, req.mulai(), req.selesai());

        // FR-3: batas durasi ruang (varian)
        if (aset.getJenis() == JenisAset.RUANG) {
            long jam = java.time.Duration.between(req.mulai(), req.selesai()).toHours();
            if (java.time.Duration.between(req.mulai(), req.selesai()).toMinutes() > (long) Varian.aktif().batasDurasiRuang * 60) {
                throw new IllegalArgumentException("Durasi peminjaman ruang melebihi batas " + Varian.aktif().batasDurasiRuang + " jam");
            }
        }

        // Validasi bentrok pakai JadwalPeminjaman (aturan domain A-01/A-07)
        JadwalPeminjaman jadwal = new JadwalPeminjaman(Varian.aktif().kuotaLaptop);
        for (Peminjaman aktif : repository.aktifUntukAset(req.kodeAset())) {
            if (!aktif.getId().equals(baru.getId())) {
                jadwal.tambah(aktif);
            }
        }
        if (jadwal.bentrok(baru)) {
            throw new PeminjamanBentrokException(baru.getAset().getKode());
        }

        // Validasi kuota laptop (DISETUJUI/DIPINJAM saja, per aturan bisnis #5 & asumsi A-07)
        if (aset.getJenis() == JenisAset.LAPTOP) {
            long aktifLaptop = repository.hitungLaptopAktif(req.peminjamId());
            if (aktifLaptop >= Varian.aktif().kuotaLaptop) {
                throw new KuotaHabisException(req.peminjamId(), Varian.aktif().kuotaLaptop);
            }
        }

        repository.simpan(baru);
        return PeminjamanResponse.dari(baru);
    }

    public PeminjamanResponse setujui(String id) {
        Peminjaman p = ambil(id);
        p.ubahStatus(StatusPeminjaman.DISETUJUI); // bisa lempar StatusTidakSahException
        repository.perbaruiStatus(id, StatusPeminjaman.DISETUJUI);
        return PeminjamanResponse.dari(repository.cariById(id).orElse(p));
    }

    public PeminjamanResponse pinjam(String id) {
        Peminjaman p = ambil(id);
        p.ubahStatus(StatusPeminjaman.DIPINJAM);
        repository.perbaruiStatus(id, StatusPeminjaman.DIPINJAM);
        Aset aset = p.getAset();
        aset.setStatus(StatusAset.DIPINJAM);
        asetDao.perbarui(aset);
        return PeminjamanResponse.dari(repository.cariById(id).orElse(p));
    }

    public PeminjamanResponse kembalikan(String id) {
        Peminjaman p = ambil(id);
        LocalDateTime sekarang = LocalDateTime.now();
        long hariTerlambat = hitungHariTerlambat(p.getSelesai(), sekarang);
        if (hariTerlambat > 0 && p.getStatus() == StatusPeminjaman.DIPINJAM) {
            p.ubahStatus(StatusPeminjaman.TERLAMBAT);
            repository.perbaruiStatus(id, StatusPeminjaman.TERLAMBAT);
            p.setStatusDariPenyimpanan(StatusPeminjaman.TERLAMBAT);
        }
        p.ubahStatus(StatusPeminjaman.DIKEMBALIKAN);
        repository.perbaruiStatus(id, StatusPeminjaman.DIKEMBALIKAN);

        Aset aset = p.getAset();
        aset.setStatus(StatusAset.TERSEDIA);
        asetDao.perbarui(aset);

        LayananDenda layanan = new LayananDenda(aturanDenda);
        long denda = layanan.hitung(aset, (int) Math.min(hariTerlambat, Integer.MAX_VALUE));
        Peminjaman hasil = repository.cariById(id).orElse(p);
        hasil.setStatusDariPenyimpanan(StatusPeminjaman.DIKEMBALIKAN);
        return PeminjamanResponse.dari(hasil, denda);
    }

    public PeminjamanResponse cari(String id) {
        return PeminjamanResponse.dari(ambil(id));
    }

    private Peminjaman ambil(String id) {
        return repository.cariById(id).orElseThrow(() -> new PeminjamanTidakDitemukanException(id));
    }

    static long hitungHariTerlambat(LocalDateTime selesai, LocalDateTime waktuKembali) {
        if (!waktuKembali.isAfter(selesai)) {
            return 0;
        }
        LocalDate due = selesai.toLocalDate();
        LocalDate back = waktuKembali.toLocalDate();
        long days = ChronoUnit.DAYS.between(due, back);
        if (days <= 0) {
            // lewat jam tapi hari kalender sama -> 1 hari (asumsi A-02)
            return 1;
        }
        return days;
    }
}
