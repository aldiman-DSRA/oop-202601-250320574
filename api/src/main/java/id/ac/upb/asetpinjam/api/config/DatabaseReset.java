package id.ac.upb.asetpinjam.api.config;

import jakarta.annotation.PostConstruct;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DatabaseReset {

    private final Supplier<Connection> koneksiSupplier;
    private final boolean resetOnStart;

    public DatabaseReset(Supplier<Connection> koneksiSupplier,
            @Value("${app.db.reset-on-start:false}") boolean resetOnStart) {
        this.koneksiSupplier = koneksiSupplier;
        this.resetOnStart = resetOnStart;
    }

    @PostConstruct
    public void reset() {
        if (!resetOnStart) {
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
