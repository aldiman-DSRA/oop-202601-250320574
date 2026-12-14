package id.ac.upb.asetpinjam.dao;

import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.factory.AsetFactory;
import id.ac.upb.asetpinjam.model.AlatLab;
import id.ac.upb.asetpinjam.model.Aset;
import id.ac.upb.asetpinjam.model.JenisAset;
import id.ac.upb.asetpinjam.model.Kondisi;
import id.ac.upb.asetpinjam.model.Laptop;
import id.ac.upb.asetpinjam.model.Ruang;
import id.ac.upb.asetpinjam.model.StatusAset;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Minggu 11: implementasi JDBC. WAJIB PreparedStatement (tidak boleh menggabung string SQL dengan input),
 * try-with-resources, dan SQLException dibungkus DataAksesException.
 * Pembuatan objek dari baris database gunakan AsetFactory (minggu 10).
 */
public class JdbcAsetDAO implements AsetDAO {

    private final Supplier<Connection> sumberKoneksi;

    public JdbcAsetDAO(Supplier<Connection> sumberKoneksi) {
        this.sumberKoneksi = sumberKoneksi;
    }

    @Override
    public void simpan(Aset aset) {
        String sql = "INSERT INTO aset (kode, nama, jenis, status, kondisi, kapasitas, spesifikasi, "
                + "nomor_inventaris, laboratorium, tingkat_risiko) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            isiParameterAset(pernyataan, aset);
            pernyataan.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menyimpan aset " + aset.getKode(), e);
        }
    }

    @Override
    public Optional<Aset> cariByKode(String kode) {
        String sql = "SELECT kode, nama, jenis, status, kondisi, kapasitas, spesifikasi, "
                + "nomor_inventaris, laboratorium, tingkat_risiko FROM aset WHERE kode = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, kode);
            try (ResultSet hasil = pernyataan.executeQuery()) {
                return hasil.next() ? Optional.of(buatAset(hasil)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mencari aset " + kode, e);
        }
    }

    @Override
    public List<Aset> semua() {
        String sql = "SELECT kode, nama, jenis, status, kondisi, kapasitas, spesifikasi, "
                + "nomor_inventaris, laboratorium, tingkat_risiko FROM aset ORDER BY kode";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql);
                ResultSet hasil = pernyataan.executeQuery()) {
            List<Aset> aset = new ArrayList<>();
            while (hasil.next()) {
                aset.add(buatAset(hasil));
            }
            return aset;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal mengambil semua aset", e);
        }
    }

    @Override
    public void perbarui(Aset aset) {
        String sql = "UPDATE aset SET nama = ?, status = ?, kondisi = ? WHERE kode = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, aset.getNama());
            pernyataan.setString(2, aset.getStatus().name());
            pernyataan.setString(3, aset.getKondisi().name());
            pernyataan.setString(4, aset.getKode());
            pernyataan.executeUpdate();
        } catch (SQLException e) {
            throw new DataAksesException("Gagal memperbarui aset " + aset.getKode(), e);
        }
    }

    @Override
    public boolean hapus(String kode) {
        String sql = "DELETE FROM aset WHERE kode = ?";
        try (Connection koneksi = sumberKoneksi.get();
                PreparedStatement pernyataan = koneksi.prepareStatement(sql)) {
            pernyataan.setString(1, kode);
            return pernyataan.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAksesException("Gagal menghapus aset " + kode, e);
        }
    }

    private static void isiParameterAset(PreparedStatement pernyataan, Aset aset) throws SQLException {
        pernyataan.setString(1, aset.getKode());
        pernyataan.setString(2, aset.getNama());
        pernyataan.setString(3, aset.getJenis().name());
        pernyataan.setString(4, aset.getStatus().name());
        pernyataan.setString(5, aset.getKondisi().name());
        pernyataan.setNull(6, Types.INTEGER);
        pernyataan.setNull(7, Types.VARCHAR);
        pernyataan.setNull(8, Types.VARCHAR);
        pernyataan.setNull(9, Types.VARCHAR);
        pernyataan.setNull(10, Types.VARCHAR);

        switch (aset.getJenis()) {
            case RUANG -> pernyataan.setInt(6, ((Ruang) aset).getKapasitas());
            case LAPTOP -> {
                Laptop laptop = (Laptop) aset;
                pernyataan.setString(7, laptop.getSpesifikasi());
                pernyataan.setString(8, laptop.getNomorInventaris());
            }
            case ALAT_LAB -> {
                AlatLab alat = (AlatLab) aset;
                pernyataan.setString(9, alat.getLaboratorium());
                pernyataan.setString(10, alat.getTingkatRisiko().name());
            }
        }
    }

    private static Aset buatAset(ResultSet hasil) throws SQLException {
        JenisAset jenis = JenisAset.valueOf(hasil.getString("jenis"));
        String[] atribut = switch (jenis) {
            case RUANG -> new String[] {Integer.toString(hasil.getInt("kapasitas"))};
            case LAPTOP -> new String[] {hasil.getString("spesifikasi"), hasil.getString("nomor_inventaris")};
            case ALAT_LAB -> new String[] {hasil.getString("laboratorium"), hasil.getString("tingkat_risiko")};
        };
        Aset aset = AsetFactory.buat(jenis, hasil.getString("kode"), hasil.getString("nama"), atribut);
        aset.setStatus(StatusAset.valueOf(hasil.getString("status")));
        aset.setKondisi(Kondisi.valueOf(hasil.getString("kondisi")));
        return aset;
    }
}
