package com.example.spamer.user.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import liquibase.integration.spring.SpringLiquibase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "spamer.schema-validation", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class UserSchemaValidator implements ApplicationRunner {

    private static final Map<String, Set<String>> REQUIRED_COLUMNS = Map.of(
            "users", Set.of("id", "username", "email", "role", "balance", "password_hash",
                    "created_at", "updated_at"),
            "user_service_subscriptions", Set.of("user_id", "service_id", "subscribed_at", "discount_percent"),
            "balance_operations", Set.of("id", "user_id", "amount", "status", "created_at"),
            "catalog_services", Set.of("id", "name", "active", "updated_at"));

    private final SpringLiquibase liquibase;

    @Override
    public void run(ApplicationArguments args) {
        try (Connection connection = liquibase.getDataSource().getConnection()) {
            DatabaseMetaData metadata = connection.getMetaData();
            String schema = connection.getSchema();
            for (Map.Entry<String, Set<String>> table : REQUIRED_COLUMNS.entrySet()) {
                for (String column : table.getValue()) {
                    try (ResultSet found = metadata.getColumns(null, schema, table.getKey(), column)) {
                        if (!found.next()) {
                            throw new IllegalStateException("Missing migrated column: " + table.getKey() + "." + column);
                        }
                    }
                }
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to validate user-service migrations", ex);
        }
    }
}
