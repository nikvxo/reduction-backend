package com.nik.reduction;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest
class ReductionApplicationTests {

    @Autowired
    private Flyway flyway;

    @Test
    void contextLoads() {
    }

    @Test
    void appliesInitialFlywayMigration() {
        assertThat(flyway.info().applied())
                .anySatisfy(migration ->
                        assertThat(migration.getVersion().getVersion()).isEqualTo("1"));
    }
}
