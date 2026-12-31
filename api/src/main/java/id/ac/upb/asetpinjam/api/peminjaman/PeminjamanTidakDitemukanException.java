package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.exception.AsetPinjamException;

public class PeminjamanTidakDitemukanException extends AsetPinjamException {
    public PeminjamanTidakDitemukanException(String id) {
        super("Peminjaman dengan id " + id + " tidak ditemukan");
    }
}
