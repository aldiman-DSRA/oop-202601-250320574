package id.ac.upb.asetpinjam.api.peminjaman;

import id.ac.upb.asetpinjam.dao.PeminjamanDAO;
import id.ac.upb.asetpinjam.model.Peminjaman;
import id.ac.upb.asetpinjam.model.StatusPeminjaman;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPeminjamanRepository {

    private final PeminjamanDAO peminjamanDao;
    private final Supplier<Connection> koneksiSupplier;

    public JdbcPeminjamanRepository(PeminjamanDAO peminjamanDao, Supplier<Connection> koneksiSupplier) {
        this.peminjamanDao = peminjamanDao;
        this.koneksiSupplier = koneksiSupplier;
    }

    public void simpan(Peminjaman peminjaman) {
        peminjamanDao.simpan(peminjaman);
    }

    public Optional<Peminjaman> cariById(String id) {
        return peminjamanDao.cariById(id);
    }

    public boolean perbaruiStatus(String id, StatusPeminjaman status) {
        return peminjamanDao.perbaruiStatus(id, status);
    }

    public List<Peminjaman> aktifUntukAset(String kodeAset) {
        String sql = "SELECT id FROM peminjaman WHERE aset_kode = ? AND status IN ('DIAJUKAN','DISETUJUI','DIPINJAM','TERLAMBAT')";
        try (Connection c = koneksiSupplier.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kodeAset);
            try (ResultSet rs = ps.executeQuery()) {
                List<Peminjaman> hasil = new ArrayList<>();
                while (rs.next()) {
                    peminjamanDao.cariById(rs.getString("id")).ifPresent(hasil::add);
                }
                return hasil;
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil peminjaman aktif untuk aset " + kodeAset, e);
        }
    }

    public long hitungLaptopAktif(String peminjamId) {
        String sql = "SELECT COUNT(*) FROM peminjaman p JOIN aset a ON a.kode = p.aset_kode "
                + "WHERE p.peminjam_id = ? AND a.jenis = 'LAPTOP' AND p.status IN ('DISETUJUI','DIPINJAM')";
        try (Connection c = koneksiSupplier.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, peminjamId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menghitung kuota laptop peminjam " + peminjamId, e);
        }
    }

    public boolean peminjamAda(String peminjamId) {
        String sql = "SELECT 1 FROM peminjam WHERE id = ?";
        try (Connection c = koneksiSupplier.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, peminjamId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memeriksa peminjam " + peminjamId, e);
        }
    }

    public void simpanPeminjamJikaBaru(String id, String nama) {
        String sql = "INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING";
        try (Connection c = koneksiSupplier.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, id);
            ps.setString(2, nama);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjam " + id, e);
        }
    }
}
