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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11 (diperluas minggu 14). Satu-satunya tempat SQL untuk peminjaman:
 * modul api mengakses tabel melalui kelas DAO ini, bukan menulis query sendiri.
 * Aset dimuat lewat AsetDAO yang diberikan, peminjam dari tabel peminjam.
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
                return hasil.next() ? Optional.of(baca(hasil)) : Optional.empty();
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

    /** Semua peminjaman; dipakai untuk laporan per periode. */
    public List<Peminjaman> semua() {
        String sql = "SELECT p.id, p.peminjam_id, pm.nama AS nama_peminjam, p.aset_kode, "
                + "p.mulai, p.selesai, p.status FROM peminjaman p "
                + "JOIN peminjam pm ON pm.id = p.peminjam_id ORDER BY p.mulai, p.id";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql);
                ResultSet hasil = pernyataan.executeQuery()) {
            List<Peminjaman> daftar = new ArrayList<>();
            while (hasil.next()) {
                daftar.add(baca(hasil));
            }
            return daftar;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil semua peminjaman", e);
        }
    }

    /** Peminjaman yang masih menempati jadwal untuk satu aset (A-07). */
    public List<Peminjaman> aktifUntukAset(String kodeAset) {
        String sql = "SELECT p.id, p.peminjam_id, pm.nama AS nama_peminjam, p.aset_kode, "
                + "p.mulai, p.selesai, p.status FROM peminjaman p "
                + "JOIN peminjam pm ON pm.id = p.peminjam_id "
                + "WHERE p.aset_kode = ? AND p.status IN ('DIAJUKAN','DISETUJUI','DIPINJAM','TERLAMBAT') "
                + "ORDER BY p.mulai, p.id";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, kodeAset);
            try (ResultSet hasil = pernyataan.executeQuery()) {
                List<Peminjaman> daftar = new ArrayList<>();
                while (hasil.next()) {
                    daftar.add(baca(hasil));
                }
                return daftar;
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil peminjaman aktif untuk aset " + kodeAset, e);
        }
    }

    /** Jumlah laptop aktif (DISETUJUI/DIPINJAM) yang dipegang satu peminjam (aturan #5 & A-07). */
    public long hitungLaptopAktif(String peminjamId) {
        String sql = "SELECT COUNT(*) FROM peminjaman p JOIN aset a ON a.kode = p.aset_kode "
                + "WHERE p.peminjam_id = ? AND a.jenis = 'LAPTOP' AND p.status IN ('DISETUJUI','DIPINJAM')";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, peminjamId);
            try (ResultSet hasil = pernyataan.executeQuery()) {
                hasil.next();
                return hasil.getLong(1);
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menghitung kuota laptop peminjam " + peminjamId, e);
        }
    }

    public boolean peminjamAda(String peminjamId) {
        String sql = "SELECT 1 FROM peminjam WHERE id = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, peminjamId);
            try (ResultSet hasil = pernyataan.executeQuery()) {
                return hasil.next();
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memeriksa peminjam " + peminjamId, e);
        }
    }

    public void simpanPeminjamJikaBaru(String id, String nama) {
        String sql = "INSERT INTO peminjam (id, nama) VALUES (?, ?) ON CONFLICT (id) DO NOTHING";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, id);
            pernyataan.setString(2, nama);
            pernyataan.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan peminjam " + id, e);
        }
    }

    private Peminjaman baca(ResultSet hasil) throws SQLException {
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
        return peminjaman;
    }
}
