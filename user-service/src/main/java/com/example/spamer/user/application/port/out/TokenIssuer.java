package com.example.spamer.user.application.port.out;

import com.example.spamer.user.application.port.in.AuthToken;
import com.example.spamer.user.domain.User;

public interface TokenIssuer {

    AuthToken issue(User user);
}
