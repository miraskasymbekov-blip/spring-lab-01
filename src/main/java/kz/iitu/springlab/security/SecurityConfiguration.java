package kz.iitu.springlab.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {


    @Bean
    @Order(1)
    SecurityFilterChain apiFilterChain(HttpSecurity http,
            @Value("${lab.perf.slow-endpoint-public:false}") boolean slowEndpointPublic) throws Exception {
        http
            .securityMatcher("/api/**", "/auth/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> {
                if (slowEndpointPublic) {
                    // Lab 13 measurement only: set to true in application-perf.yml, false everywhere else
                    auth.requestMatchers(HttpMethod.GET, "/api/slow").permitAll();
                }
                auth
                .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/shelves/**").hasAuthority("SCOPE_" + TokenService.READ)
                .requestMatchers("/api/shelves/**").hasAuthority("SCOPE_" + TokenService.WRITE)
                .requestMatchers(HttpMethod.GET, "/api/books/**").hasAuthority("SCOPE_" + TokenService.READ)
                .requestMatchers("/api/books/**").hasAuthority("SCOPE_" + TokenService.WRITE)
                .anyRequest().denyAll();
            })
            .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())));
        return http.build();
    }


    private JwtAuthenticationConverter jwtConverter() {
        JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            List<GrantedAuthority> authorities = new ArrayList<>(scopes.convert(jwt));
            List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles != null) {
                roles.forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
            }
            return authorities;
        });
        return converter;
    }

    @Bean
    @Order(2)
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // "/" is forwarded internally to /index.html, and /error renders every 403 body:
                // both go through these rules again, so denyAll() would break them
                .requestMatchers("/", "/index.html", "/login", "/error", "/css/**").permitAll()
                // four levels: anonymous, user, librarian (variant 11), administrator
                .requestMatchers(HttpMethod.GET, "/books/**").hasAnyRole("USER", "LIBRARIAN", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/books").hasAnyRole("LIBRARIAN", "ADMIN")   // create
                .requestMatchers("/books/**").hasRole("ADMIN")                                 // edit, delete
                .requestMatchers("/admin/**").hasRole("ADMIN")
                // lab 13: health is public, the rest of the actuator (caches, metrics) only for an administrator
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .formLogin(form -> form.permitAll())
            .httpBasic(basic -> { })     // lab 13: lets curl -u admin:... read /actuator/caches
            .logout(logout -> logout.logoutSuccessUrl("/?logout"));
        // CSRF is deliberately NOT touched: it is on by default
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
