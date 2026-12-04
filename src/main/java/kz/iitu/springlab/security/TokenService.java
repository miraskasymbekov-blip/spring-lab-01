package kz.iitu.springlab.security;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Issues signed access tokens: who the user is (sub), what they may do (scope) and their roles. */
@Service
public class TokenService {

    public static final String READ = "books:read";
    public static final String WRITE = "books:write";
    public static final Set<String> KNOWN_SCOPES = Set.of(READ, WRITE);

    private final AppUserRepository users;
    private final JwtEncoder encoder;
    private final Clock clock;
    private final JwtProperties properties;

    public TokenService(AppUserRepository users, JwtEncoder encoder, Clock clock, JwtProperties properties) {
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
        this.properties = properties;
    }

    /** An empty {@code requested} set means "the least I can get": read only. */
    public String issue(String username, Set<String> requested) {
        List<String> unknown = requested.stream().filter(s -> !KNOWN_SCOPES.contains(s)).sorted().toList();
        if (!unknown.isEmpty()) {
            throw new InvalidScopeException(unknown);
        }

        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new UnknownUserException(username));
        if (!user.isEnabled()) {
            throw new IllegalStateException("Account " + username + " is disabled");
        }

        List<String> scopes = new ArrayList<>(requested.isEmpty() ? Set.of(READ) : requested);
        scopes.sort(String::compareTo);

        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(properties.ttl()))
                .claim("scope", String.join(" ", scopes))
                .claim("roles", user.getRoles().stream().sorted().toList())
                .build();

        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
