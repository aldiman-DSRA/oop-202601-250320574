package id.ac.upb.asetpinjam.api.aset;

import id.ac.upb.asetpinjam.model.Aset;

/**
 * Operasi pembaruan aset di luar kontrak {@link AsetRepository} yang disediakan dosen.
 * Dipakai oleh {@link AsetService} untuk FR-1 (ubah aset) tanpa menaruh SQL di service/controller.
 */
public interface AsetRepositoryWriter {

    void perbarui(Aset aset);
}
