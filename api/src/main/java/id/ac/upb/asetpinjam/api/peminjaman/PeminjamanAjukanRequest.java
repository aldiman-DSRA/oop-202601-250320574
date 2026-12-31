package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record PeminjamanAjukanRequest(
        @NotBlank(message = "Id peminjaman wajib diisi") String id,
        @NotBlank(message = "Id peminjam wajib diisi") String peminjamId,
        @NotBlank(message = "Nama peminjam wajib diisi") String peminjamNama,
        @NotBlank(message = "Kode aset wajib diisi") String kodeAset,
        @NotNull(message = "Waktu mulai wajib diisi") LocalDateTime mulai,
        @NotNull(message = "Waktu selesai wajib diisi") LocalDateTime selesai) {
}
