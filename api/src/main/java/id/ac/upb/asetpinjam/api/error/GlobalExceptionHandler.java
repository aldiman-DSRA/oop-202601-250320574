package id.ac.upb.asetpinjam.api.error;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import id.ac.upb.asetpinjam.api.aset.AsetSudahAdaException;
import id.ac.upb.asetpinjam.api.aset.AsetTidakDitemukanException;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanSudahAdaException;
import id.ac.upb.asetpinjam.api.peminjaman.PeminjamanTidakDitemukanException;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.exception.KuotaHabisException;
import id.ac.upb.asetpinjam.exception.PeminjamanBentrokException;
import id.ac.upb.asetpinjam.exception.StatusTidakSahException;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Minggu 12-13: satu tempat memetakan exception ke respons HTTP berbentuk KesalahanApi.
 *
 * <p>Semua kesalahan yang keluar dari API memakai bentuk {@link KesalahanApi}:
 * validasi (@Valid, JSON tak terbaca, constraint) -> 400 dengan "kesalahan" per field;
 * aturan domain (IllegalArgumentException, mis. dari AsetFactory) -> 400 dengan "pesan";
 * tidak ditemukan -> 404; konflik -> 409; error tak terduga -> 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AsetTidakDitemukanException.class)
    public ResponseEntity<KesalahanApi> asetTidakDitemukan(AsetTidakDitemukanException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new KesalahanApi(HttpStatus.NOT_FOUND.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(PeminjamanTidakDitemukanException.class)
    public ResponseEntity<KesalahanApi> peminjamanTidakDitemukan(PeminjamanTidakDitemukanException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new KesalahanApi(HttpStatus.NOT_FOUND.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<KesalahanApi> sumberTidakDitemukan(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new KesalahanApi(HttpStatus.NOT_FOUND.value(),
                        "Endpoint atau berkas tidak ditemukan", Map.of()));
    }

    @ExceptionHandler(AsetSudahAdaException.class)
    public ResponseEntity<KesalahanApi> asetSudahAda(AsetSudahAdaException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(PeminjamanSudahAdaException.class)
    public ResponseEntity<KesalahanApi> peminjamanSudahAda(PeminjamanSudahAdaException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(PeminjamanBentrokException.class)
    public ResponseEntity<KesalahanApi> bentrok(PeminjamanBentrokException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(KuotaHabisException.class)
    public ResponseEntity<KesalahanApi> kuotaHabis(KuotaHabisException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(StatusTidakSahException.class)
    public ResponseEntity<KesalahanApi> statusTidakSah(StatusTidakSahException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new KesalahanApi(HttpStatus.CONFLICT.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<KesalahanApi> tidakValid(MethodArgumentNotValidException e) {
        Map<String, String> kesalahan = new LinkedHashMap<>();
        for (FieldError error : e.getBindingResult().getFieldErrors()) {
            kesalahan.put(error.getField(), error.getDefaultMessage());
        }
        e.getBindingResult().getGlobalErrors().forEach(error ->
                kesalahan.put("objek", error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(), "Permintaan tidak valid", kesalahan));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<KesalahanApi> jsonTidakTerbaca(HttpMessageNotReadableException e) {
        Map<String, String> kesalahan = new LinkedHashMap<>();
        if (e.getCause() instanceof InvalidFormatException format) {
            String field = format.getPath().stream()
                    .map(JsonMappingException.Reference::getFieldName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));
            if (!field.isBlank()) {
                kesalahan.put(field, "Nilai " + field + " tidak dikenal atau tidak valid");
            }
        }
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(),
                        kesalahan.isEmpty() ? "Format permintaan JSON tidak valid" : "Permintaan tidak valid",
                        kesalahan));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<KesalahanApi> constraintTidakTerpenuhi(ConstraintViolationException e) {
        Map<String, String> kesalahan = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(violation ->
                kesalahan.put(violation.getPropertyPath().toString(), violation.getMessage()));
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(), "Permintaan tidak valid", kesalahan));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<KesalahanApi> parameterTidakValid(Exception e) {
        String nama = e instanceof MissingServletRequestParameterException missing
                ? missing.getParameterName()
                : ((MethodArgumentTypeMismatchException) e).getName();
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(),
                        "Parameter " + nama + " tidak valid", Map.of(nama, "Nilai " + nama + " tidak valid")));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<KesalahanApi> argumenTidakValid(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(new KesalahanApi(HttpStatus.BAD_REQUEST.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(DataAksesException.class)
    public ResponseEntity<KesalahanApi> dataAkses(DataAksesException e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new KesalahanApi(HttpStatus.INTERNAL_SERVER_ERROR.value(), e.getMessage(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<KesalahanApi> kesalahanServer(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new KesalahanApi(HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        "Terjadi kesalahan pada server", Map.of()));
    }
}
