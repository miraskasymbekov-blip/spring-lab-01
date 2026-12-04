package kz.iitu.springlab.security;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(
        @NotBlank String secret,                       // HS256 needs at least 32 bytes
        @DefaultValue("15m") Duration ttl,
        @DefaultValue("spring-lab") String issuer) { }
