package kz.iitu.springlab.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Lab 12, task 1 (variant 11): unit tests for TokenService.
 * No Spring context: plain objects, the repository and the encoder are Mockito mocks.
 */
@ExtendWith(MockitoExtension.class)
class TokenServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789abcdefghij";
    private static final Instant NOW = Instant.parse("2026-11-20T10:00:00Z");
    private static final JwtProperties PROPERTIES = new JwtProperties(SECRET, Duration.ofMinutes(15), "spring-lab");

    @Mock AppUserRepository users;
    @Mock JwtEncoder encoder;

    TokenService service;

    @BeforeEach
    void setUp() {
        service = new TokenService(users, encoder, Clock.fixed(NOW, ZoneOffset.UTC), PROPERTIES);
    }

    @Test
    @DisplayName("the token string produced by the encoder is what the caller gets back")
    void returnsTheTokenTheEncoderSigned() {
        given(users.findByUsername("librarian")).willReturn(Optional.of(librarian()));
        given(encoder.encode(any())).willReturn(signedJwt("header.payload.signature"));

        String token = service.issue("librarian", Set.of(TokenService.READ));

        assertThat(token).isEqualTo("header.payload.signature");
    }

    @Test
    @DisplayName("a username that is not in app_user is rejected and nothing is signed")
    void unknownUserIsRejected() {
        given(users.findByUsername("ghost")).willReturn(Optional.empty());

        assertThatThrownBy(() -> service.issue("ghost", Set.of(TokenService.READ)))
                .isInstanceOf(UnknownUserException.class)
                .hasMessageContaining("ghost");

        verifyNoInteractions(encoder);
    }

    @Test
    @DisplayName("the encoder receives subject, issuer, expiry, sorted scope and roles")
    void encoderReceivesTheExpectedClaims() {
        given(users.findByUsername("librarian")).willReturn(Optional.of(librarian()));
        given(encoder.encode(any())).willReturn(signedJwt("t"));

        service.issue("librarian", Set.of(TokenService.WRITE, TokenService.READ));

        ArgumentCaptor<JwtEncoderParameters> captured = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(encoder).encode(captured.capture());
        var claims = captured.getValue().getClaims();
        assertThat(claims.getSubject()).isEqualTo("librarian");
        assertThat(claims.getClaimAsString("iss")).isEqualTo("spring-lab");
        assertThat(claims.getIssuedAt()).isEqualTo(NOW);
        assertThat(claims.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        assertThat((String) claims.getClaim("scope")).isEqualTo("books:read books:write");
        assertThat(claims.<java.util.List<String>>getClaim("roles")).containsExactly("LIBRARIAN", "USER");
        assertThat(captured.getValue().getJwsHeader().getAlgorithm()).isEqualTo(MacAlgorithm.HS256);
    }

    // Task 5: the test written for the yellow line "requested.isEmpty() ? Set.of(READ) : requested".
    // Every test above asked for scopes explicitly, so only one way through the ternary had ever been taken.
    @Test
    @DisplayName("a token requested with no scope at all gets read-only access")
    void emptyScopeDefaultsToReadOnly() {
        given(users.findByUsername("librarian")).willReturn(Optional.of(librarian()));
        given(encoder.encode(any())).willReturn(signedJwt("t"));

        service.issue("librarian", Set.of());

        ArgumentCaptor<JwtEncoderParameters> captured = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(encoder).encode(captured.capture());
        assertThat((String) captured.getValue().getClaims().getClaim("scope")).isEqualTo("books:read");
    }

    // The branch named by variant 11: a token requested with an unknown scope.
    @Test
    @DisplayName("an unknown scope is refused before the user is even looked up")
    void unknownScopeIsRefused() {
        assertThatThrownBy(() -> service.issue("librarian", Set.of(TokenService.READ, "admin:all")))
                .isInstanceOf(InvalidScopeException.class)
                .hasMessageContaining("admin:all")
                .satisfies(e -> assertThat(((InvalidScopeException) e).getScopes()).containsExactly("admin:all"));

        verifyNoInteractions(users, encoder);
    }

    // Extra requirement of variant 11: an assertion on the decoded claims. A real signer and verifier here,
    // so what is checked is the token itself, not the parameters passed to a mock.
    @Test
    @DisplayName("a real signed token decodes back to the claims that were put into it")
    void decodedTokenCarriesTheClaims() {
        given(users.findByUsername("librarian")).willReturn(Optional.of(librarian()));
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var realEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // the decoder checks exp against the real clock, so this one test signs with the real clock too
        var realClockService = new TokenService(users, realEncoder, Clock.systemUTC(), PROPERTIES);

        Jwt decoded = decoder.decode(realClockService.issue("librarian", Set.of(TokenService.READ, TokenService.WRITE)));

        assertThat(decoded.getSubject()).isEqualTo("librarian");
        assertThat(decoded.getClaimAsString("iss")).isEqualTo("spring-lab");
        assertThat(decoded.getClaimAsString("scope")).isEqualTo("books:read books:write");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("LIBRARIAN", "USER");
        assertThat(Duration.between(decoded.getIssuedAt(), decoded.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
    }

    private static AppUser librarian() {
        return new AppUser("librarian", "$2a$10$irrelevant-for-this-test", Set.of("USER", "LIBRARIAN"));
    }

    private static Jwt signedJwt(String tokenValue) {
        return Jwt.withTokenValue(tokenValue).header("alg", "HS256").claim("sub", "librarian").build();
    }
}
