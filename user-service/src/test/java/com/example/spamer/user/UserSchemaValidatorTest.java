package com.example.spamer.user;

import static org.assertj.core.api.Assertions.assertThatCode;

import com.example.spamer.user.config.UserSchemaValidator;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class UserSchemaValidatorTest extends AbstractIntegrationTest {

    @Autowired
    SpringLiquibase liquibase;

    @Test
    void migratedSchemaPassesValidation() {
        assertThatCode(() -> new UserSchemaValidator(liquibase).run(null)).doesNotThrowAnyException();
    }

    @Test
    void missingMigratedTablesFailValidation() throws Exception {
        String schema = "missing_migrations";
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA IF NOT EXISTS " + schema);
        }
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl() + "&currentSchema=" + schema,
                POSTGRES.getUsername(), POSTGRES.getPassword());
        SpringLiquibase emptySchemaLiquibase = new SpringLiquibase();
        emptySchemaLiquibase.setDataSource(dataSource);

        assertThatCode(() -> new UserSchemaValidator(emptySchemaLiquibase).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing migrated column:");
    }
}
