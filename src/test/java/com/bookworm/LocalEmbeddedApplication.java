package com.bookworm;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.nio.file.Path;
import org.springframework.boot.SpringApplication;

/**
 * Local-only launcher for machines without PostgreSQL or Docker. Starts an embedded PostgreSQL 16
 * (data persisted in .local-db, port 5433) and then the normal application against it.
 * Run with: ./mvnw spring-boot:test-run
 */
public final class LocalEmbeddedApplication {

    private LocalEmbeddedApplication() {}

    public static void main(String[] args) throws Exception {
        EmbeddedPostgres pg = EmbeddedPostgres.builder()
                .setPort(5433)
                .setDataDirectory(Path.of(".local-db"))
                .setCleanDataDirectory(false)
                .start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                pg.close();
            } catch (Exception ignored) {
                // best effort on shutdown
            }
        }));
        System.setProperty("spring.datasource.url", pg.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "postgres");
        SpringApplication.run(BookWormApplication.class, args);
    }
}
