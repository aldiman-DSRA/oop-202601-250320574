package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.time.LocalDateTime;

public record PeminjamanResponse(
        String id,
        String peminjamId,
        String namaPeminjam,
        String kodeAset,
        LocalDateTime mulai,
        LocalDateTime selesai,
        StatusPeminjaman status,
        Long denda) {

    public static PeminjamanResponse dari(Peminjaman p) {
        return new PeminjamanResponse(p.getId(), p.getPeminjam().id(), p.getPeminjam().nama(),
                p.getAset().getKode(), p.getMulai(), p.getSelesai(), p.getStatus(), null);
    }

    public static PeminjamanResponse dari(Peminjaman p, long denda) {
        return new PeminjamanResponse(p.getId(), p.getPeminjam().id(), p.getPeminjam().nama(),
                p.getAset().getKode(), p.getMulai(), p.getSelesai(), p.getStatus(), denda);
    }
}
