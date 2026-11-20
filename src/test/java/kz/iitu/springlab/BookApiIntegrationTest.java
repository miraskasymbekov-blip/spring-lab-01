package kz.iitu.springlab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lab 12, task 4: the whole application on a random port against a REAL PostgreSQL in a Docker container.
 * Flyway V1..V6 run on an empty database every time; @ServiceConnection points the datasource at the container.
 * Security: the test logs in through /auth/login and sends the bearer token it gets back (no jwt() shortcut).
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureRestTestClient
class BookApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");   // static: one start per class

    @Autowired RestTestClient client;
    @Autowired JdbcTemplate jdbc;

    @Test
    void flywayMigrationsRanOnARealPostgres() {
        String version = jdbc.queryForObject("select version()", String.class);
        Integer applied = jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class);
        System.out.println("[IT] database = " + version);
        System.out.println("[IT] flyway migrations applied = " + applied);

        assertThat(version).startsWith("PostgreSQL 17");
        assertThat(applied).isEqualTo(6);
    }

    @Test
    void createsThenReadsBackABook() {
        String token = loginAs("librarian", "librarian123", "books:read books:write");

        client.post().uri("/api/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"title\":\"Dune\",\"author\":\"Frank Herbert\",\"year\":1965}")
                .exchange()
                .expectStatus().isCreated();

        client.get().uri("/api/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.title == 'Dune')]").exists();
    }

    @Test
    void requestWithoutATokenIs401() {
        client.get().uri("/api/books").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void wrongPasswordIs401() {
        client.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", "librarian", "password", "wrong"))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void unknownScopeAtLoginIs400WithAProblemDetail() {
        client.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", "user", "password", "user123", "scope", "admin:all"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.title").isEqualTo("Invalid scope")
                .jsonPath("$.detail").isEqualTo("Unknown scope: admin:all");
    }

    private String loginAs(String username, String password, String scope) {
        var body = client.post().uri("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", password, "scope", scope))
                .exchange()
                .expectStatus().isOk()
                .returnResult(Map.class)
                .getResponseBody();
        assertThat(body).containsKey("accessToken");
        return (String) body.get("accessToken");
    }
}
