package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import kz.iitu.springlab.security.JwtProperties;
import kz.iitu.springlab.security.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

/** POST /auth/login: username, password and an optional space-separated scope in, a bearer token out. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authentication;
    private final TokenService tokens;
    private final JwtProperties properties;

    public AuthController(AuthenticationManager authentication, TokenService tokens, JwtProperties properties) {
        this.authentication = authentication;
        this.tokens = tokens;
        this.properties = properties;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        authentication.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));

        Set<String> scopes = request.scope() == null || request.scope().isBlank()
                ? Set.of()
                : new LinkedHashSet<>(Arrays.asList(request.scope().trim().split("\\s+")));

        String token = tokens.issue(request.username(), scopes);
        return new TokenResponse(token, "Bearer", properties.ttl().toSeconds());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password, String scope) { }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) { }
}
