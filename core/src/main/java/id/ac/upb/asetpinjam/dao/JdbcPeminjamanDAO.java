package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.model.Peminjam;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11. Aturan sama dengan JdbcAsetDAO. Aset dimuat lewat AsetDAO yang diberikan,
 * peminjam dari tabel peminjam (join atau query terpisah, keputusan Anda).
 */
public class JdbcPeminjamanDAO implements PeminjamanDAO {

    private final Supplier<Connection> sumberKoneksi;
    private final AsetDAO asetDao;

    public JdbcPeminjamanDAO(Supplier<Connection> sumberKoneksi, AsetDAO asetDao) {
        this.sumberKoneksi = sumberKoneksi;
        this.asetDao = asetDao;
    }

    @Override
    public void simpan(Peminjaman peminjaman) {
        String sql = "INSERT INTO peminjaman (id, peminjam_id, aset_kode, mulai, selesai, status) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, peminjaman.getId());
            pernyataan.setString(2, peminjaman.getPeminjam().id());
            pernyataan.setString(3, peminjaman.getAset().getKode());
            pernyataan.setTimestamp(4, Timestamp.valueOf(peminjaman.getMulai()));
            pernyataan.setTimestamp(5, Timestamp.valueOf(peminjaman.getSelesai()));
            pernyataan.setString(6, peminjaman.getStatus().name());
            pernyataan.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjaman " + peminjaman.getId(), e);
        }
    }

    @Override
    public Optional<Peminjaman> cariById(String id) {
        String sql = "SELECT p.id, p.peminjam_id, pm.nama AS nama_peminjam, p.aset_kode, "
                + "p.mulai, p.selesai, p.status FROM peminjaman p "
                + "JOIN peminjam pm ON pm.id = p.peminjam_id WHERE p.id = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, id);
            try (ResultSet hasil = pernyataan.executeQuery()) {
                if (!hasil.next()) {
                    return Optional.empty();
                }
                String kodeAset = hasil.getString("aset_kode");
                Peminjam peminjam = new Peminjam(hasil.getString("peminjam_id"), hasil.getString("nama_peminjam"));
                Peminjaman peminjaman = new Peminjaman(
                        hasil.getString("id"),
                        peminjam,
                        asetDao.cariByKode(kodeAset).orElseThrow(
                                () -> new IllegalStateException("Aset peminjaman tidak ditemukan: " + kodeAset)),
                        hasil.getTimestamp("mulai").toLocalDateTime(),
                        hasil.getTimestamp("selesai").toLocalDateTime());
                peminjaman.setStatusDariPenyimpanan(StatusPeminjaman.valueOf(hasil.getString("status")));
                return Optional.of(peminjaman);
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari peminjaman " + id, e);
        }
    }

    @Override
    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        String sql = "UPDATE peminjaman SET status = ? WHERE id = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, status.name());
            pernyataan.setString(2, id);
            return pernyataan.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memperbarui status peminjaman " + id, e);
        }
    }
}
