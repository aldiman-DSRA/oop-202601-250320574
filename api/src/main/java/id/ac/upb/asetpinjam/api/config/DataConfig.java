package id.ac.upb.asetpinjam.api.config;

import id.ac.upb.asetpinjam.dao.AsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcAsetDAO;
import id.ac.upb.asetpinjam.dao.JdbcPeminjamanDAO;
import id.ac.upb.asetpinjam.dao.PeminjamanDAO;
import id.ac.upb.asetpinjam.denda.DendaFlat;
import id.ac.upb.asetpinjam.exception.DataAksesException;
import id.ac.upb.asetpinjam.kontrak.AturanDenda;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.function.Supplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class DataConfig {

    /** True bila DB_URL tersedia lewat properti Spring atau environment variable. */
    public static boolean dbTersedia(Environment env) {
        return firstNonBlank(env.getProperty("DB_URL"), System.getenv("DB_URL"),
                env.getProperty("app.db.url")) != null;
    }

    @Bean
    public Supplier<Connection> koneksiSupplier(Environment env) {
        return () -> {
            String url = firstNonBlank(env.getProperty("DB_URL"), System.getenv("DB_URL"),
                    env.getProperty("app.db.url"));
            String user = firstNonBlank(env.getProperty("DB_USER"), System.getenv("DB_USER"),
                    env.getProperty("app.db.user"));
            String password = firstNonBlank(env.getProperty("DB_PASSWORD"), System.getenv("DB_PASSWORD"),
                    env.getProperty("app.db.password"));
            if (url == null || url.isBlank()) {
                throw new IllegalStateException("DB_URL belum diatur (lihat .env.example dan docker-compose.yml)");
            }
            try {
                return DriverManager.getConnection(url, user, password);
            } catch (SQLException e) {
                throw new DataAksesException("Gagal membuka koneksi database", e);
            }
        };
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    @Bean
    public AsetDAO asetDAO(Supplier<Connection> koneksiSupplier) {
        return new JdbcAsetDAO(koneksiSupplier);
    }

    @Bean
    public PeminjamanDAO peminjamanDAO(Supplier<Connection> koneksiSupplier, AsetDAO asetDAO) {
        return new JdbcPeminjamanDAO(koneksiSupplier, asetDAO);
    }

    @Bean
    public AturanDenda aturanDenda() {
        return new DendaFlat();
    }
}
