package com.nik.reduction;

import com.nik.reduction.model.PantryItem;
import com.nik.reduction.repository.PantryRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@TestPropertySource(properties = {
        "spring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect",
        "security.jwt.secret=test-secret-for-jwt-signing-must-be-at-least-32-bytes"
})
class PostgresMigrationIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine");

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PantryRepository pantryRepository;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Test
    void migratesPostgresAndPersistsEntities() {
        assertThat(flyway.info().applied())
                .anySatisfy(migration ->
                        assertThat(migration.getVersion().getVersion()).isEqualTo("1"));
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_name IN ('pantry_items', 'recipes', 'ingredients')",
                Integer.class)).isEqualTo(3);

        PantryItem item = new PantryItem();
        item.setName("PostgreSQL migration test");
        item.setQuantity(1);
        item.setUnit("item");
        item.setExpirationDate(LocalDate.now().plusDays(1));

        PantryItem saved = pantryRepository.saveAndFlush(item);

        assertThat(saved.getId()).isNotNull();
        assertThat(pantryRepository.findById(saved.getId()))
                .get()
                .extracting(PantryItem::getName)
                .isEqualTo("PostgreSQL migration test");
    }
}
