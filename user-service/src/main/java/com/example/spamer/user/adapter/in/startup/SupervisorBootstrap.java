package com.example.spamer.user.adapter.in.startup;

import com.example.spamer.user.application.port.in.ManageUsersUseCase;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Пользователей создают только супервайзеры, поэтому первого из них нужно откуда-то взять.
 * При старте, если в базе нет ни одного супервайзера, он создаётся из
 * {@code SUPERVISOR_USERNAME}/{@code SUPERVISOR_PASSWORD}.
 */
@Component
@RequiredArgsConstructor
public class SupervisorBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SupervisorBootstrap.class);

    private final ManageUsersUseCase users;

    @Value("${spamer.security.bootstrap.username:}")
    private String username;

    @Value("${spamer.security.bootstrap.password:}")
    private String password;

    @Value("${spamer.security.bootstrap.email:supervisor@spamer.local}")
    private String email;

    @Override
    public void run(ApplicationArguments args) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            log.info("Supervisor bootstrap is off: SUPERVISOR_USERNAME/SUPERVISOR_PASSWORD not set");
            return;
        }
        if (Boolean.TRUE.equals(users.ensureSupervisor(username, password, email).block())) {
            log.info("Created initial supervisor '{}'", username);
        }
    }
}
