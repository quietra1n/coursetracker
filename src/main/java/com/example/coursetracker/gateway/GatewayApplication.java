package com.example.coursetracker.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/** Публичный фасад: Thymeleaf UI, JWT, JPA/PostgreSQL и вызовы catalog по HTTP. */
@SpringBootApplication(
        scanBasePackages = {
                "com.example.coursetracker.gateway",
                "com.example.coursetracker.common"
        },
        exclude = UserDetailsServiceAutoConfiguration.class
)
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
