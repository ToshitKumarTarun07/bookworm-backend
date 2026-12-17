package com.bookworm.support;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Real PostgreSQL 16 for integration tests. Uses Testcontainers when Docker is available (CI, most dev
 * machines); otherwise falls back to an embedded PostgreSQL 16 binary so the suite still runs.
 * One database is shared by every test class in the JVM; tests use unique emails/data to stay independent.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static String url;
    private static String username;
    private static String password;

    static {
        try {
            if (DockerClientFactory.instance().isDockerAvailable()) {
                PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16");
                pg.start();
                url = pg.getJdbcUrl();
                username = pg.getUsername();
                password = pg.getPassword();
            } else {
                EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
                url = pg.getJdbcUrl("postgres", "postgres");
                username = "postgres";
                password = "postgres";
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> username);
        registry.add("spring.datasource.password", () -> password);
    }
}
