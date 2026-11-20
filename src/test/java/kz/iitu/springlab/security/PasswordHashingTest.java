package kz.iitu.springlab.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/** Lab 10, task 2.2: the same password hashed twice gives two different hashes, and both still verify. */
class PasswordHashingTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void samePasswordGivesDifferentHashes() {
        String first = encoder.encode("user123");
        String second = encoder.encode("user123");

        System.out.println("[BCRYPT] user123, run 1: " + first);
        System.out.println("[BCRYPT] user123, run 2: " + second);
        System.out.println("[BCRYPT] hashes equal?   " + first.equals(second));
        System.out.println("[BCRYPT] length          " + first.length());
        System.out.println("[BCRYPT] prefix          " + first.substring(0, 7));
        System.out.println("[BCRYPT] admin123       : " + encoder.encode("admin123"));

        assertThat(first).isNotEqualTo(second);                    // a random salt per call
        assertThat(first).hasSize(60).startsWith("$2a$10$");
        assertThat(encoder.matches("user123", first)).isTrue();    // ... yet both verify
        assertThat(encoder.matches("user123", second)).isTrue();
        assertThat(encoder.matches("wrong", first)).isFalse();
    }
}
