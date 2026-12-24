package com.example.spamer.catalog.adapter.in.web;

import com.example.spamer.catalog.adapter.in.web.dto.CreateServiceRequest;
import com.example.spamer.catalog.adapter.in.web.dto.PatchServiceRequest;
import com.example.spamer.catalog.adapter.in.web.dto.ServiceResponse;
import com.example.spamer.catalog.application.port.in.ManageCatalogUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * Входной web-адаптер. API реактивный (WebFlux), а сценарии и JPA блокирующие: каждый вызов
 * сценария уходит на {@code boundedElastic}, чтобы не занимать потоки event loop.
 */
@RestController
@RequestMapping("/api/v1/services")
@Validated
@RequiredArgsConstructor
public class ServiceController {

    /** Каталог читают все вошедшие, а меняют только супервайзер и оператор закупок. */
    static final String CAN_EDIT = "hasAnyRole('SUPERVISOR', 'BUY_OPERATOR')";

    private final ManageCatalogUseCase catalog;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(CAN_EDIT)
    public Mono<ServiceResponse> create(@Valid @RequestBody CreateServiceRequest req,
                                        ServerHttpResponse response) {
        return blocking(() -> CatalogWebMapper.toResponse(catalog.create(CatalogWebMapper.toCommand(req))))
                .doOnNext(created -> response.getHeaders()
                        .setLocation(URI.create("/api/v1/services/" + created.id())));
    }

    @GetMapping("/{id}")
    public Mono<ServiceResponse> get(@PathVariable UUID id) {
        return blocking(() -> CatalogWebMapper.toResponse(catalog.get(id)));
    }

    @GetMapping
    public Mono<List<ServiceResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            ServerHttpResponse response) {
        Mono<List<ServiceResponse>> items = blocking(() -> catalog.list(page, size).stream()
                .map(CatalogWebMapper::toResponse)
                .toList());
        return Mono.zip(items, blocking(catalog::count))
                .map(result -> {
                    response.getHeaders().set("X-Total-Count", String.valueOf(result.getT2()));
                    return result.getT1();
                });
    }

    @PutMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public Mono<ServiceResponse> replace(
            @PathVariable UUID id, @Valid @RequestBody CreateServiceRequest req) {
        return blocking(() -> CatalogWebMapper.toResponse(
                catalog.replace(id, CatalogWebMapper.toCommand(req))));
    }

    @PatchMapping("/{id}")
    @PreAuthorize(CAN_EDIT)
    public Mono<ServiceResponse> patch(
            @PathVariable UUID id, @Valid @RequestBody PatchServiceRequest req) {
        return blocking(() -> CatalogWebMapper.toResponse(
                catalog.patch(id, CatalogWebMapper.toCommand(req))));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(CAN_EDIT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return Mono.<Void>fromRunnable(() -> catalog.delete(id))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private static <T> Mono<T> blocking(Callable<T> call) {
        return Mono.fromCallable(call).subscribeOn(Schedulers.boundedElastic());
    }
}
