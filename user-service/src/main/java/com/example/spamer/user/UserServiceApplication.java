package com.example.spamer.user;

import com.example.spamer.common.feign.FeignCircuitBreakerConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@EnableFeignClients
@Import(FeignCircuitBreakerConfig.class)
public class UserServiceApplication {
doc
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
