package kz.iitu.springlab.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Lab 10, screenshot 4: what is really stored in app_user, and what the UserDetailsService builds from it. */
@SpringBootTest
class AppUserTableTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired DatabaseUserDetailsService userDetailsService;

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        System.out.println("[SQL] select username, password_hash from app_user;");
        List<Map<String, Object>> rows = jdbc.queryForList("select username, password_hash from app_user");
        for (Map<String, Object> row : rows) {
            System.out.printf("[SQL] %-10s | %s%n", row.get("USERNAME"), row.get("PASSWORD_HASH"));
        }
        System.out.println("[SQL] (" + rows.size() + " rows)");

        assertThat(rows).hasSize(3);
        assertThat(rows).allSatisfy(r -> assertThat((String) r.get("PASSWORD_HASH"))
                .hasSize(60).startsWith("$2a$10$"));
    }

    @Test
    void userDetailsServiceReturnsHashAndAuthorities() {
        UserDetails admin = userDetailsService.loadUserByUsername("admin");
        System.out.println("[UDS] username    = " + admin.getUsername());
        System.out.println("[UDS] password    = " + admin.getPassword());
        System.out.println("[UDS] authorities = " + admin.getAuthorities());
        System.out.println("[UDS] enabled     = " + admin.isEnabled());

        assertThat(admin.getPassword()).startsWith("$2a$10$");
        assertThat(admin.getAuthorities()).extracting(Object::toString)
                .containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
    }
}
