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
        if (items == null) {
            throw new IllegalArgumentException("Items tidak boleh null");
        }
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
        if (semua == null) {
            throw new IllegalArgumentException("Daftar tidak boleh null");
        }
        if (halaman < 0) {
            throw new IllegalArgumentException("Halaman tidak boleh negatif");
        }
        if (ukuran <= 0) {
            throw new IllegalArgumentException("Ukuran harus lebih dari 0");
        }
        long awal = (long) halaman * ukuran;
        if (awal >= semua.size()) {
            return new Halaman<>(List.of(), halaman, ukuran, semua.size());
        }
        int mulai = (int) awal;
        int akhir = (int) Math.min(awal + ukuran, semua.size());
        return new Halaman<>(semua.subList(mulai, akhir), halaman, ukuran, semua.size());
    }
}