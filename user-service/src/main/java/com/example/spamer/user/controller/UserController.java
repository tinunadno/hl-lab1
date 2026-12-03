package com.example.spamer.user.controller;

import com.example.spamer.user.dto.CreateUserRequest;
import com.example.spamer.user.dto.PatchUserRequest;
import com.example.spamer.user.dto.UserResponse;
import com.example.spamer.user.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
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

@RestController
@RequestMapping("/api/v1/users")
@Validated
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<UserResponse> create(@Valid @RequestBody CreateUserRequest req,
                                     ServerHttpResponse response) {
        return service.create(req).doOnNext(created -> response.getHeaders()
                .setLocation(URI.create("/api/v1/users/" + created.id())));
    }

    @GetMapping("/{id}")
    public Mono<UserResponse> get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping
    public Mono<List<UserResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            ServerHttpResponse response) {
        return Mono.zip(service.list(page, size).collectList(), service.count())
                .map(result -> {
                    response.getHeaders().set("X-Total-Count", String.valueOf(result.getT2()));
                    return result.getT1();
                });
    }

    @PutMapping("/{id}")
    public Mono<UserResponse> replace(
            @PathVariable UUID id, @Valid @RequestBody CreateUserRequest req) {
        return service.replace(id, req);
    }

    @PatchMapping("/{id}")
    public Mono<UserResponse> patch(
            @PathVariable UUID id, @Valid @RequestBody PatchUserRequest req) {
        return service.patch(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return service.delete(id);
    }
}
