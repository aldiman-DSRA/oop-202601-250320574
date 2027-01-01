package id.ac.upb.asetpinjam.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import id.ac.upb.asetpinjam.config.Varian;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Minggu 14: integrasi penuh controller -> service -> repository/DAO.
 * Konteks baru dibuat SEBELUM tiap tes agar data (DB maupun cadangan memori) selalu bersih.
 */
@Tag("week14")
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class Minggu14IntegrasiApiTest {

    @Autowired
    private MockMvc mvc;

    private void buatAset(String json) throws Exception {
        mvc.perform(post("/api/aset").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    private static String ruang(String kode) {
        return "{\"jenis\":\"RUANG\",\"kode\":\"" + kode + "\",\"nama\":\"Aula " + kode + "\",\"kapasitas\":40}";
    }

    private static String laptop(String kode) {
        return "{\"jenis\":\"LAPTOP\",\"kode\":\"" + kode + "\",\"nama\":\"Laptop " + kode
                + "\",\"spesifikasi\":\"i5\",\"nomorInventaris\":\"INV-" + kode + "\"}";
    }

    private static String ajukan(String id, String peminjamId, String kodeAset, LocalDateTime mulai,
            LocalDateTime selesai) {
        return """
                {"id":"%s","peminjamId":"%s","peminjamNama":"Peminjam %s","kodeAset":"%s",
                 "mulai":"%s","selesai":"%s"}
                """.formatted(id, peminjamId, peminjamId, kodeAset, mulai, selesai);
    }

    private static LocalDateTime besok(int jam) {
        return LocalDate.now().plusDays(1).atTime(jam, 0);
    }

    @Test
    void alurLengkapAjukanSetujuiPinjamKembalikan() throws Exception {
        buatAset(laptop("L-14A"));
        LocalDateTime mulai = besok(9);
        LocalDateTime selesai = besok(11);

        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-1", "M-01", "L-14A", mulai, selesai)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DIAJUKAN"))
                .andExpect(jsonPath("$.denda").doesNotExist());

        mvc.perform(post("/api/peminjaman/P-14-1/setujui"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISETUJUI"));

        mvc.perform(post("/api/peminjaman/P-14-1/pinjam"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIPINJAM"));
        mvc.perform(get("/api/aset/L-14A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIPINJAM"));

        mvc.perform(post("/api/peminjaman/P-14-1/kembalikan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIKEMBALIKAN"))
                .andExpect(jsonPath("$.denda").value(0));
        mvc.perform(get("/api/aset/L-14A"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("TERSEDIA"));
        mvc.perform(get("/api/peminjaman/P-14-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIKEMBALIKAN"));
    }

    @Test
    void pengembalianTerlambatMenghitungDendaDenganAturanDenda() throws Exception {
        buatAset(laptop("L-14B"));
        LocalDateTime mulai = LocalDate.now().minusDays(3).atTime(9, 0);
        LocalDateTime selesai = LocalDate.now().minusDays(2).atTime(11, 0);
        long dendaHarapan = 2L * 2L * Varian.aktif().dendaPerHari; // 2 hari * multiplier LAPTOP(2x) * tarif

        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-LATE", "M-02", "L-14B", mulai, selesai)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/P-14-LATE/setujui")).andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/P-14-LATE/pinjam")).andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/P-14-LATE/kembalikan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIKEMBALIKAN"))
                .andExpect(jsonPath("$.denda").value(dendaHarapan));
    }

    @Test
    void bentrokDitolakDanBatasDurasiRuangDitegakkan() throws Exception {
        buatAset(ruang("R-14A"));
        LocalDateTime mulai = besok(9);

        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-A1", "M-03", "R-14A", mulai, mulai.plusHours(2))))
                .andExpect(status().isCreated());

        // Tumpang tindih -> 409 KesalahanApi
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-A2", "M-04", "R-14A",
                                mulai.plusHours(1), mulai.plusHours(3))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.pesan").exists());

        // Back-to-back (A-01) diperbolehkan
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-A3", "M-04", "R-14A",
                                mulai.plusHours(2), mulai.plusHours(4))))
                .andExpect(status().isCreated());

        // Melebihi batas durasi RUANG varian -> 400 KesalahanApi
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-A4", "M-05", "R-14A",
                                mulai.plusHours(5),
                                mulai.plusHours(6 + Varian.aktif().batasDurasiJam))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.pesan", containsString("Durasi")));
    }

    @Test
    void kuotaLaptopDiperiksaUlangSaatPersetujuan() throws Exception {
        buatAset(laptop("L-14Q1"));
        buatAset(laptop("L-14Q2"));
        buatAset(laptop("L-14Q3"));
        int kuota = Varian.aktif().kuotaLaptop;
        LocalDateTime mulai = besok(9);

        // DIAJUKAN tidak memakan kuota (A-07), jadi kuota + 1 pengajuan tetap diterima
        for (int i = 1; i <= kuota + 1; i++) {
            mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                            .content(ajukan("P-14-Q" + i, "M-06", "L-14Q" + i,
                                    mulai.plusHours(3L * (i - 1)), mulai.plusHours(3L * i))))
                    .andExpect(status().isCreated());
        }
        for (int i = 1; i <= kuota; i++) {
            mvc.perform(post("/api/peminjaman/P-14-Q" + i + "/setujui"))
                    .andExpect(status().isOk());
        }
        // Persetujuan ke-(kuota+1) ditolak karena kuota aktif penuh
        mvc.perform(post("/api/peminjaman/P-14-Q" + (kuota + 1) + "/setujui"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.pesan").exists());
    }

    @Test
    void transisiStatusTidakSahDanIdTidakDitemukanMengembalikanKesalahanApi() throws Exception {
        buatAset(ruang("R-14S"));
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-S", "M-07", "R-14S", besok(9), besok(11))))
                .andExpect(status().isCreated());

        // DIAJUKAN -> DIPINJAM tidak sah
        mvc.perform(post("/api/peminjaman/P-14-S/pinjam"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
        // DIAJUKAN -> DITOLAK sah, lalu DITOLAK -> DISETUJUI tidak sah
        mvc.perform(post("/api/peminjaman/P-14-S/tolak"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DITOLAK"));
        mvc.perform(post("/api/peminjaman/P-14-S/setujui"))
                .andExpect(status().isConflict());
        // DIAJUKAN -> DIBATALKAN tidak sah (A-06)
        mvc.perform(post("/api/peminjaman/P-14-S/batalkan"))
                .andExpect(status().isConflict());
        // DISETUJUI -> DIBATALKAN sah & membebaskan jadwal (A-05/A-06/A-07)
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-B", "M-07", "R-14S", besok(9), besok(11))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman/P-14-B/setujui"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/peminjaman/P-14-B/batalkan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIBATALKAN"));
        mvc.perform(get("/api/peminjaman/TIDAK-ADA"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void fr1UbahDanCariAsetTanpaMengubahKode() throws Exception {
        buatAset(ruang("R-14U"));
        mvc.perform(put("/api/aset/R-14U").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"RUANG\",\"kode\":\"R-14U\","
                                + "\"nama\":\"Aula Baru\",\"kapasitas\":120}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kode").value("R-14U"))
                .andExpect(jsonPath("$.nama").value("Aula Baru"));
        mvc.perform(get("/api/aset").param("kata", "BARU").param("jenis", "RUANG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].kode").value("R-14U"));
        mvc.perform(get("/api/aset").param("jenis", "LAPTOP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        // Mengubah jenis aset ditolak
        mvc.perform(put("/api/aset/R-14U").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"LAPTOP\",\"kode\":\"R-14U\",\"nama\":\"X\","
                                + "\"spesifikasi\":\"i5\",\"nomorInventaris\":\"INV-X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void fr7LaporanPeriodeMenghitungStatusDanJenisDenganStream() throws Exception {
        buatAset(ruang("R-14L"));
        buatAset(laptop("L-14L"));
        LocalDateTime mulai = besok(9);
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-L1", "M-08", "R-14L", mulai, mulai.plusHours(2))))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/peminjaman").contentType(MediaType.APPLICATION_JSON)
                        .content(ajukan("P-14-L2", "M-09", "L-14L", mulai.plusHours(3), mulai.plusHours(5))))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/laporan/peminjaman-per-periode")
                        .param("mulai", mulai.minusHours(1).toString())
                        .param("selesai", mulai.plusHours(6).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.perStatus.DIAJUKAN").value(2))
                .andExpect(jsonPath("$.perJenisAset.RUANG").value(1))
                .andExpect(jsonPath("$.perJenisAset.LAPTOP").value(1));

        mvc.perform(get("/api/laporan/peminjaman-per-periode")
                        .param("mulai", mulai.plusHours(6).toString())
                        .param("selesai", mulai.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void controllerDanServiceTidakBerisiSql() throws Exception {
        Path root = Path.of("src/main/java/id/ac/upb/asetpinjam/api");
        try (Stream<Path> berkas = Files.walk(root)) {
            var sumber = berkas.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith("Controller.java")
                            || p.getFileName().toString().endsWith("Service.java"))
                    .toList();
            assertThat(sumber).isNotEmpty();
            for (Path p : sumber) {
                String isi = Files.readString(p).toUpperCase();
                assertThat(isi).as("SQL di %s", p.getFileName())
                        .doesNotContain("SELECT ", "INSERT ", "UPDATE ", "DELETE FROM", "PREPAREDSTATEMENT",
                                "DRIVERMANAGER");
            }
        }
    }
}
