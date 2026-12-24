package com.example.spamer.user.adapter.out.security;

import com.example.spamer.common.security.JwtTokenIssuer;
import com.example.spamer.common.security.JwtTokenIssuer.IssuedToken;
import com.example.spamer.user.application.port.in.AuthToken;
import com.example.spamer.user.application.port.out.TokenIssuer;
import com.example.spamer.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Выпуск JWT общим для всех сервисов {@link JwtTokenIssuer}. */
@Component
@RequiredArgsConstructor
public class JwtTokenIssuerAdapter implements TokenIssuer {

    private final JwtTokenIssuer jwt;

    @Override
    public AuthToken issue(User user) {
        IssuedToken token = jwt.issueForUser(user.id(), user.username(), user.role().name());
        return new AuthToken(token.value(), token.expiresAt(), user.id(), user.role());
    }
}
