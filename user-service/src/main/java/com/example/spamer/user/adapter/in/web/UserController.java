package com.example.spamer.user.adapter.in.web;

import com.example.spamer.common.security.CurrentUser;
import com.example.spamer.user.api.CreateUserRequest;
import com.example.spamer.user.api.PatchUserRequest;
import com.example.spamer.user.api.UserResponse;
import com.example.spamer.user.application.port.in.ManageUsersUseCase;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

    private final ManageUsersUseCase users;

    /** Пользователей создают только супервайзеры. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Mono<UserResponse> create(@Valid @RequestBody CreateUserRequest req,
                                     @Parameter(hidden = true) ServerHttpResponse response) {
        return users.create(UserWebMapper.toCommand(req))
                .map(UserWebMapper::toResponse)
                .doOnNext(created -> response.getHeaders()
                        .setLocation(URI.create("/api/v1/users/" + created.id())));
    }

    @GetMapping("/me")
    public Mono<UserResponse> me(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return users.me(CurrentUser.from(jwt)).map(UserWebMapper::toResponse);
    }

    /** Супервайзер и другие сервисы видят любого пользователя, остальные только себя. */
    @GetMapping("/{id}")
    public Mono<UserResponse> get(
            @PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return users.get(id, CurrentUser.from(jwt)).map(UserWebMapper::toResponse);
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Mono<List<UserResponse>> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @Parameter(hidden = true) ServerHttpResponse response) {
        return Mono.zip(users.list(page, size).map(UserWebMapper::toResponse).collectList(), users.count())
                .map(result -> {
                    response.getHeaders().set("X-Total-Count", String.valueOf(result.getT2()));
                    return result.getT1();
                });
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Mono<UserResponse> replace(
            @PathVariable UUID id, @Valid @RequestBody CreateUserRequest req) {
        return users.replace(id, UserWebMapper.toCommand(req)).map(UserWebMapper::toResponse);
    }

    /** Супервайзер меняет что угодно, владелец профиля только email и пароль. */
    @PatchMapping("/{id}")
    public Mono<UserResponse> patch(
            @PathVariable UUID id, @Valid @RequestBody PatchUserRequest req,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return users.patch(id, UserWebMapper.toCommand(req), CurrentUser.from(jwt))
                .map(UserWebMapper::toResponse);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Mono<Void> delete(
            @PathVariable UUID id, @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return users.delete(id, CurrentUser.from(jwt));
    }
}
