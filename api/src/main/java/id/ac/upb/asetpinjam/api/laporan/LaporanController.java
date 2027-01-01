package id.ac.upb.asetpinjam.api.laporan;

import id.ac.upb.asetpinjam.api.aset.AsetRepository;
import id.ac.upb.asetpinjam.model.Aset;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Minggu 13: laporan memakai stream. */
@RestController
@RequestMapping("/api/laporan")
public class LaporanController {

    private final AsetRepository repository;

    public LaporanController(AsetRepository repository) {
        this.repository = repository;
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
}
