package id.ac.upb.asetpinjam.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import id.ac.upb.asetpinjam.api.common.Halaman;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Unit test generics Halaman<T> tanpa konteks Spring / database. */
@Tag("week13")
class HalamanTest {

    @Test
    void membagiDaftarSesuaiHalamanDanUkuran() {
        Halaman<String> hasil = Halaman.dari(List.of("A", "B", "C", "D", "E"), 1, 2);

        assertEquals(List.of("C", "D"), hasil.items());
        assertEquals(1, hasil.halaman());
        assertEquals(2, hasil.ukuran());
        assertEquals(5, hasil.total());
    }

    @Test
    void halamanDiLuarJumlahDataMengembalikanDaftarKosong() {
        Halaman<String> hasil = Halaman.dari(List.of("A", "B"), 5, 2);

        assertTrue(hasil.items().isEmpty());
        assertEquals(2, hasil.total());
    }

    @Test
    void halamanTerakhirBerisiSisaData() {
        Halaman<Integer> hasil = Halaman.dari(List.of(1, 2, 3, 4, 5), 2, 2);

        assertEquals(List.of(5), hasil.items());
        assertEquals(5, hasil.total());
    }

    @Test
    void menolakArgumenTidakValid() {
        assertThrows(IllegalArgumentException.class, () -> Halaman.dari(List.of("A"), -1, 2));
        assertThrows(IllegalArgumentException.class, () -> Halaman.dari(List.of("A"), 0, 0));
        assertThrows(IllegalArgumentException.class, () -> Halaman.dari(null, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> new Halaman<>(List.of("A"), 0, 2, -1));
    }

    @Test
    void itemsBersifatImmutable() {
        Halaman<String> hasil = Halaman.dari(List.of("A", "B"), 0, 2);

        assertThrows(UnsupportedOperationException.class, () -> hasil.items().add("C"));
    }
}
