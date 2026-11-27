package id.ac.upb.asetpinjam.exception;

/** Minggu 9: jadwal peminjaman bentrok. Pesan menyebut kode aset yang bentrok. */
public class PeminjamanBentrokException extends AsetPinjamException {

    public PeminjamanBentrokException() {
        super("Peminjaman bentrok dengan jadwal yang sudah ada");
    }

    public PeminjamanBentrokException(String kodeAset) {
        super("Peminjaman aset " + kodeAset + " bentrok dengan jadwal yang sudah ada");
    }
}
