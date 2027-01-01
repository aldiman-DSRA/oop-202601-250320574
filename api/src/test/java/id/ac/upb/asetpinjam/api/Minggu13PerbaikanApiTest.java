package id.ac.upb.asetpinjam.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

/** Perbaikan Minggu 13: generik terpakai, bentuk error seragam, dan stream yang deterministik. */
@Tag("week13")
@SpringBootTest
@AutoConfigureMockMvc
// Konteks baru dibuat SEBELUM tiap tes agar DatabaseReset/in-memory selalu bersih,
// terlepas dari urutan eksekusi kelas tes di CI (AFTER_EACH tidak membersihkan tes pertama).
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class Minggu13PerbaikanApiTest {

    @Autowired
    private MockMvc mvc;

    private void kirim(String json) throws Exception {
        mvc.perform(post("/api/aset").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
    }

    @Test
    void endpointHalamanMengembalikanPembungkusGenerik() throws Exception {
        kirim("{\"jenis\":\"RUANG\",\"kode\":\"R-1\",\"nama\":\"A\",\"kapasitas\":10}");
        kirim("{\"jenis\":\"RUANG\",\"kode\":\"R-2\",\"nama\":\"B\",\"kapasitas\":20}");
        kirim("{\"jenis\":\"LAPTOP\",\"kode\":\"L-1\",\"nama\":\"C\",\"spesifikasi\":\"i5\",\"nomorInventaris\":\"INV-1\"}");

        mvc.perform(get("/api/aset/halaman").param("halaman", "0").param("ukuran", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.halaman").value(0))
                .andExpect(jsonPath("$.ukuran").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].kode").value("L-1"));
    }

    @Test
    void halamanTidakValidMengembalikanKesalahanApi() throws Exception {
        mvc.perform(get("/api/aset/halaman").param("halaman", "-1").param("ukuran", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.pesan").exists());

        mvc.perform(get("/api/aset/halaman").param("halaman", "0").param("ukuran", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.kesalahan.ukuran").exists());
    }

    @Test
    void jenisEnumTidakDikenalDipetakanKeKesalahanPerField() throws Exception {
        mvc.perform(post("/api/aset").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"MEJA\",\"kode\":\"M-1\",\"nama\":\"Meja\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.kesalahan.jenis").exists());
    }

    @Test
    void jsonRusakTetapBentukKesalahanApi() throws Exception {
        mvc.perform(post("/api/aset").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jenis\":\"RUANG\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.pesan").exists());
    }

    @Test
    void endpointTidakDitemukanTetapBentukKesalahanApi() throws Exception {
        mvc.perform(get("/api/tidak-tersedia"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.pesan").exists());
    }

    @Test
    void laporanPerJenisMemakaiUrutanDeterministik() throws Exception {
        kirim("{\"jenis\":\"LAPTOP\",\"kode\":\"L-1\",\"nama\":\"C\",\"spesifikasi\":\"i5\",\"nomorInventaris\":\"INV-1\"}");
        kirim("{\"jenis\":\"RUANG\",\"kode\":\"R-1\",\"nama\":\"A\",\"kapasitas\":10}");
        kirim("{\"jenis\":\"RUANG\",\"kode\":\"R-2\",\"nama\":\"B\",\"kapasitas\":20}");

        mvc.perform(get("/api/laporan/aset-per-jenis"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"LAPTOP\":1,\"RUANG\":2")));
    }

    @Test
    void dokumentasiOpenApiMemuatEndpointHalaman() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/aset/halaman")));
    }
}
