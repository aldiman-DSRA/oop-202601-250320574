package id.ac.upb.asetpinjam.api.laporan;

import java.time.LocalDateTime;
import java.util.Map;

/** Rekap peminjaman yang overlap dengan suatu periode (FR-7), dibuat dengan stream. */
public record LaporanPeriodeResponse(
        LocalDateTime dari,
        LocalDateTime sampai,
        long total,
        Map<String, Long> perStatus,
        Map<String, Long> perJenisAset) {
}
