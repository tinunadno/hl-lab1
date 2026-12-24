package com.example.spamer.user.adapter.in.web;

import com.example.spamer.user.api.LoginRequest;
import com.example.spamer.user.api.TokenResponse;
import com.example.spamer.user.application.port.in.AuthenticateUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticateUseCase auth;

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Получить JWT по имени и паролю")
    public Mono<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req.username(), req.password()).map(UserWebMapper::toResponse);
    }
}
