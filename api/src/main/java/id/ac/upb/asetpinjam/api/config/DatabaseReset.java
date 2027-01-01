package id.ac.upb.asetpinjam.api.config;

import jakarta.annotation.PostConstruct;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
public class DatabaseReset {

    private final Supplier<Connection> koneksiSupplier;
    private final boolean resetOnStart;
    private final boolean dbTersedia;

    public DatabaseReset(Supplier<Connection> koneksiSupplier, Environment env,
            @Value("${app.db.reset-on-start:false}") boolean resetOnStart) {
        this.koneksiSupplier = koneksiSupplier;
        this.resetOnStart = resetOnStart;
        this.dbTersedia = DataConfig.dbTersedia(env);
    }

    @PostConstruct
    public void reset() {
        // Tanpa DB_URL (mis. uji lokal minggu 12-13), tidak ada database yang perlu di-reset.
        if (!resetOnStart || !dbTersedia) {
            return;
        }
        try (Connection c = koneksiSupplier.get()) {
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM peminjaman")) { ps.executeUpdate(); }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM aset")) { ps.executeUpdate(); }
        } catch (Exception e) {
            throw new RuntimeException("Gagal mereset database test", e);
        }
    }
}
