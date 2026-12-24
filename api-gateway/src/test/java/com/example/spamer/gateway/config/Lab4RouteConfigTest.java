package com.example.spamer.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

@SpringBootTest
class Lab4RouteConfigTest {

    @Autowired
    RouteLocator routes;

    @Test
    void filesAndNotificationsAreRoutedThroughCircuitBreakers() {
        Map<String, Route> byId = routes.getRoutes()
                .collect(Collectors.toMap(Route::getId, r -> r, (a, b) -> a))
                .block();

        assertThat(byId).containsKeys(Lab4RouteConfig.FILES_ROUTE_ID, Lab4RouteConfig.NOTIFICATIONS_ROUTE_ID);
        assertThat(byId.get(Lab4RouteConfig.FILES_ROUTE_ID).getUri()).isEqualTo(URI.create("lb://file-service"));
        assertThat(byId.get(Lab4RouteConfig.NOTIFICATIONS_ROUTE_ID).getUri())
                .isEqualTo(URI.create("lb://notification-service"));
        assertThat(byId.get(Lab4RouteConfig.FILES_ROUTE_ID).getFilters()).isNotEmpty();
        assertThat(byId.get(Lab4RouteConfig.NOTIFICATIONS_ROUTE_ID).getFilters()).isNotEmpty();
    }
}
