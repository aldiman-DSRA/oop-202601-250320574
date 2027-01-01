package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanService;
import id.ac.upb.asetpinjam.model.Peminjaman;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Minggu 13-14: laporan memakai stream, tanpa SQL di controller. */
@RestController
@RequestMapping("/api/laporan")
public class LaporanController {

    private final AsetRepository repository;
    private final PeminjamanService peminjamanService;

    public LaporanController(AsetRepository repository, PeminjamanService peminjamanService) {
        this.repository = repository;
        this.peminjamanService = peminjamanService;
    }

    /**
     * Mengembalikan jumlah aset per jenis, mis. {"RUANG":2,"LAPTOP":1}.
     * Jenis yang belum punya aset tidak muncul. Dibuat dengan stream + groupingBy/counting.
     */
    @GetMapping("/aset-per-jenis")
    public Map<String, Long> asetPerJenis() {
        return repository.semua().stream()
                .collect(Collectors.groupingBy(
                        aset -> aset.getJenis().name(),
                        TreeMap::new,
                        Collectors.counting()));
    }

    /** FR-7: rekap peminjaman yang beririsan dengan periode [mulai, selesai]. */
    @GetMapping("/peminjaman-per-periode")
    public LaporanPeriodeResponse peminjamanPerPeriode(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime mulai,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime selesai) {
        if (!selesai.isAfter(mulai)) {
            throw new IllegalArgumentException("Waktu selesai periode harus setelah waktu mulai");
        }
        List<Peminjaman> dipilih = peminjamanService.semua().stream()
                .filter(p -> !p.getMulai().isAfter(selesai) && !p.getSelesai().isBefore(mulai))
                .toList();
        Map<String, Long> perStatus = dipilih.stream()
                .collect(Collectors.groupingBy(p -> p.getStatus().name(), TreeMap::new, Collectors.counting()));
        Map<String, Long> perJenis = dipilih.stream()
                .collect(Collectors.groupingBy(p -> p.getAset().getJenis().name(),
                        TreeMap::new, Collectors.counting()));
        return new LaporanPeriodeResponse(mulai, selesai, dipilih.size(), perStatus, perJenis);
    }
}
