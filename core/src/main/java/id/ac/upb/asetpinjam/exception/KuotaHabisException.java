package id.ac.upb.asetpinjam.exception;

/** Minggu 9: kuota peminjaman peminjam sudah habis. Pesan menyebut peminjam dan kuotanya. */
public class KuotaHabisException extends AsetPinjamException {

    public KuotaHabisException() {
        super("Kuota laptop peminjam sudah habis");
    }

    public KuotaHabisException(String idPeminjam, int kuota) {
        super("Kuota laptop peminjam " + idPeminjam + " sudah habis: " + kuota + " laptop aktif maksimal");
    }
}
