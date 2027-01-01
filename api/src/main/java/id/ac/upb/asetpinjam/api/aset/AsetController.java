package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.api.common.Halaman;
import id.ac.upb.asetpinjam.model.JenisAset;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Minggu 12 (diperluas minggu 14). Kontrak HTTP:
 * POST   /api/aset                     -> 201 + AsetResponse
 * GET    /api/aset?kata=&jenis=        -> 200 + daftar AsetResponse (filter opsional)
 * GET    /api/aset/halaman             -> 200 + Halaman&lt;AsetResponse&gt; (halaman, ukuran)
 * GET    /api/aset/{kode}              -> 200 + AsetResponse, atau 404
 * PUT    /api/aset/{kode}              -> 200 + AsetResponse, atau 404/400
 * DELETE /api/aset/{kode}              -> 204, atau 404
 * Controller TIDAK berisi logika bisnis atau SQL; panggil AsetService.
 */
@RestController
@RequestMapping("/api/aset")
public class AsetController {

    private final AsetService service;

    public AsetController(AsetService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AsetResponse> buat(@Valid @RequestBody AsetRequest permintaan) {
        AsetResponse dibuat = service.buat(permintaan);
        return ResponseEntity.status(HttpStatus.CREATED).body(dibuat);
    }

    @GetMapping
    public List<AsetResponse> semua(
            @RequestParam(required = false) String kata,
            @RequestParam(required = false) JenisAset jenis) {
        return service.cari(kata, jenis);
    }

    /** Minggu 13: contoh pemakaian nyata kelas generik Halaman<T> pada respons API. */
    @GetMapping("/halaman")
    public Halaman<AsetResponse> halaman(
            @RequestParam(defaultValue = "0") int halaman,
            @RequestParam(defaultValue = "10") int ukuran) {
        return service.semuaHalaman(halaman, ukuran);
    }

    @GetMapping("/{kode}")
    public AsetResponse cari(@PathVariable String kode) {
        return service.cari(kode);
    }

    @PutMapping("/{kode}")
    public AsetResponse ubah(@PathVariable String kode, @Valid @RequestBody AsetRequest permintaan) {
        return service.ubah(kode, permintaan);
    }

    @DeleteMapping("/{kode}")
    public ResponseEntity<Void> hapus(@PathVariable String kode) {
        service.hapus(kode);
        return ResponseEntity.noContent().build();
    }
}
