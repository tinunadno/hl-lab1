package com.example.spamer.dispatch.client;

import com.example.spamer.common.feign.FeignErrorTranslator;
import com.example.spamer.user.api.BalanceResponse;
import com.example.spamer.user.api.DebitRequest;
import com.example.spamer.user.api.RefundRequest;
import com.example.spamer.user.api.UserResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;


@Component
public class UserClientFallbackFactory implements FallbackFactory<UserClient> {

    private static final String DEPENDENCY = "user-service";

    @Override
    public UserClient create(Throwable cause) {
        return new UserClient() {
            @Override
            public UserResponse get(UUID id) {
                throw FeignErrorTranslator.translate(DEPENDENCY, cause);
            }

            @Override
            public BalanceResponse debit(UUID id, DebitRequest request) {
                throw FeignErrorTranslator.translate(DEPENDENCY, cause);
            }

            @Override
            public BalanceResponse refund(UUID id, RefundRequest request) {
                throw FeignErrorTranslator.translate(DEPENDENCY, cause);
            }
        };
    }
}
