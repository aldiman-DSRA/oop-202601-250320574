package id.ac.upb.asetpinjam.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import id.ac.upb.asetpinjam.api.aset.AsetController;
import id.ac.upb.asetpinjam.api.aset.AsetRequest;
import id.ac.upb.asetpinjam.api.aset.AsetSudahAdaException;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.api.error.GlobalExceptionHandler;
import id.ac.upb.asetpinjam.api.error.KesalahanApi;
import id.ac.upb.asetpinjam.model.JenisAset;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

/** Unit test pemetaan exception ke KesalahanApi tanpa konteks Spring / database. */
@Tag("week13")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void validasiGagalMemetakanPesanPerField() throws Exception {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(
                new AsetRequest(null, "", "", null, null, null, null, null), "AsetRequest");
        binding.addError(new FieldError("AsetRequest", "kode", "Kode aset wajib diisi"));
        binding.addError(new FieldError("AsetRequest", "jenis", "Jenis aset wajib diisi"));
        MethodParameter parameter = new MethodParameter(
                AsetController.class.getDeclaredMethod("buat", AsetRequest.class), 0);
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(parameter, binding);

        ResponseEntity<KesalahanApi> respons = handler.tidakValid(exception);

        assertEquals(HttpStatus.BAD_REQUEST, respons.getStatusCode());
        assertEquals(400, respons.getBody().status());
        assertEquals("Kode aset wajib diisi", respons.getBody().kesalahan().get("kode"));
        assertEquals("Jenis aset wajib diisi", respons.getBody().kesalahan().get("jenis"));
    }

    @Test
    void aturanDomainDilanggarMenjadi400DenganPesan() {
        ResponseEntity<KesalahanApi> respons =
                handler.argumenTidakValid(new IllegalArgumentException("Kapasitas tidak boleh negatif"));

        assertEquals(HttpStatus.BAD_REQUEST, respons.getStatusCode());
        assertEquals("Kapasitas tidak boleh negatif", respons.getBody().pesan());
        assertTrue(respons.getBody().kesalahan().isEmpty());
    }

    @Test
    void nilaiEnumTidakDikenalDipetakanKeFieldJenis() {
        InvalidFormatException format = new InvalidFormatException(
                null, "Nilai tidak dikenal", "MEJA", JenisAset.class);
        format.prependPath(new JsonMappingException.Reference(null, "jenis"));
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "Gagal membaca JSON", format, new MockHttpInputMessage(new byte[0]));

        ResponseEntity<KesalahanApi> respons = handler.jsonTidakTerbaca(exception);

        assertEquals(HttpStatus.BAD_REQUEST, respons.getStatusCode());
        assertNotNull(respons.getBody().kesalahan().get("jenis"));
        assertNotNull(respons.getBody().pesan());
    }

    @Test
    void formatJsonRusakTetapBentukKesalahanApi() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "JSON tidak valid", new IllegalStateException("unterminated"),
                new MockHttpInputMessage(new byte[0]));

        ResponseEntity<KesalahanApi> respons = handler.jsonTidakTerbaca(exception);

        assertEquals(HttpStatus.BAD_REQUEST, respons.getStatusCode());
        assertNotNull(respons.getBody().pesan());
        assertTrue(respons.getBody().kesalahan().isEmpty());
    }

    @Test
    void konflikDanTidakDitemukanMemakaiKesalahanApi() {
        ResponseEntity<KesalahanApi> konflik = handler.asetSudahAda(new AsetSudahAdaException("R-1"));
        ResponseEntity<KesalahanApi> tidakAda = handler.asetTidakDitemukan(new AsetTidakDitemukanException("R-2"));

        assertEquals(HttpStatus.CONFLICT, konflik.getStatusCode());
        assertEquals(409, konflik.getBody().status());
        assertNotNull(konflik.getBody().pesan());
        assertEquals(HttpStatus.NOT_FOUND, tidakAda.getStatusCode());
        assertEquals(404, tidakAda.getBody().status());
        assertNotNull(tidakAda.getBody().pesan());
    }
}
