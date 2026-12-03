package com.example.spamer.configserver;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.cloud.config.environment.Environment;
import org.springframework.cloud.config.environment.PropertySource;
import org.springframework.cloud.config.server.environment.EnvironmentRepository;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("native")
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.service-registry.auto-registration.enabled=false"
})
class ConfigServerApplicationTest {

    @Autowired
    EnvironmentRepository environments;

    @Autowired
    HealthEndpoint health;

    @Test
    void healthUsesExistingDevConfigurationOnMainBranch() {
        assertThat(health.health().getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void devProfileReadsEachServiceFromItsDirectory() {
        assertThat(properties("user-service", "dev"))
                .containsEntry("server.port", 8081)
                .containsEntry("spring.liquibase.enabled", true)
                .containsEntry("spamer.schema-validation.enabled", true)
                .containsEntry("spamer.circuit-breaker.sliding-window-size", 10);
        assertThat(properties("catalog-service", "dev")).containsEntry("server.port", 8082);
        assertThat(properties("dispatch-service", "dev"))
                .containsEntry("server.port", 8083);
        assertThat(properties("dispatch-service", "dev").get("spamer.sender.target-url").toString())
                .contains("test-receiver/inbox");
        assertThat(properties("api-gateway", "dev"))
                .containsEntry("spring.cloud.gateway.server.webflux.routes[0].id", "user-service")
                .containsEntry("spamer.gateway.timeout-seconds", 60);
    }

    @Test
    void defaultProfileDoesNotLoadDevOnlyConfiguration() {
        assertThat(properties("user-service", "default"))
                .doesNotContainKey("server.port");
        assertThat(properties("api-gateway", "default"))
                .doesNotContainKey("spring.cloud.gateway.server.webflux.routes[0].id");
    }

    private Map<String, Object> properties(String application, String profile) {
        Environment environment = environments.findOne(application, profile, "main");
        Map<String, Object> merged = new LinkedHashMap<>();
        for (PropertySource source : environment.getPropertySources()) {
            source.getSource().forEach((key, value) -> merged.putIfAbsent(String.valueOf(key), value));
        }
        return merged;
    }
}
