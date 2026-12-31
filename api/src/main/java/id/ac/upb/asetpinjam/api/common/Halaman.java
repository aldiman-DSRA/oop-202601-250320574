package id.ac.upb.asetpinjam.api.common;

import java.util.List;

/**
 * Pembungkus generik untuk hasil daftar/paginasi sederhana.
 * Dipakai agar bentuk respons daftar bisa konsisten tanpa mengikat ke tipe data tertentu.
 *
 * @param <T> tipe item dalam daftar
 */
public record Halaman<T>(List<T> items, int halaman, int ukuran, long total) {

    public Halaman {
        items = List.copyOf(items);
        if (halaman < 0) {
            throw new IllegalArgumentException("Halaman tidak boleh negatif");
        }
        if (ukuran <= 0) {
            throw new IllegalArgumentException("Ukuran harus lebih dari 0");
        }
        if (total < 0) {
            throw new IllegalArgumentException("Total tidak boleh negatif");
        }
    }

    public static <T> Halaman<T> dari(List<T> semua, int halaman, int ukuran) {
        if (halaman < 0) {
            throw new IllegalArgumentException("Halaman tidak boleh negatif");
        }
        if (ukuran <= 0) {
            throw new IllegalArgumentException("Ukuran harus lebih dari 0");
        }
        int awal = halaman * ukuran;
        if (awal >= semua.size()) {
            return new Halaman<>(List.of(), halaman, ukuran, semua.size());
        }
        int akhir = Math.min(awal + ukuran, semua.size());
        return new Halaman<>(semua.subList(awal, akhir), halaman, ukuran, semua.size());
    }
}