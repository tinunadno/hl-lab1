package com.example.spamer.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Маршруты новых сервисов лабораторной №4. Заданы в коде, как и {@link AuthRouteConfig}, чтобы
 * не зависеть от содержимого config-repo. У каждого маршрута свой circuit breaker и fallback.
 */
@Configuration
public class Lab4RouteConfig {

    public static final String FILES_ROUTE_ID = "file-service";
    public static final String NOTIFICATIONS_ROUTE_ID = "notification-service";

    @Bean
    public RouteLocator lab4Routes(RouteLocatorBuilder routes) {
        return routes.routes()
                .route(FILES_ROUTE_ID, r -> r
                        .path("/api/v1/files", "/api/v1/files/**")
                        .filters(f -> f.circuitBreaker(cb -> cb
                                .setName("file-service")
                                .setFallbackUri("forward:/fallback/file-service")))
                        .uri("lb://file-service"))
                .route(NOTIFICATIONS_ROUTE_ID, r -> r
                        .path("/api/v1/notifications", "/api/v1/notifications/**")
                        .filters(f -> f.circuitBreaker(cb -> cb
                                .setName("notification-service")
                                .setFallbackUri("forward:/fallback/notification-service")))
                        .uri("lb://notification-service"))
                .build();
    }
}
