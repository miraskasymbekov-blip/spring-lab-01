package kz.iitu.springlab.security;

import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Lab 12, task 3: the data slice. Runs on an embedded H2 that @DataJpaTest substitutes for the datasource
 * (said out loud: this is NOT the integration database), with the Flyway migrations applied.
 * Every test rolls back, so rows written here never leak into another test.
 */
@DataJpaTest
class AppUserRepositoryTest {

    @Autowired AppUserRepository repository;
    @Autowired TestEntityManager em;

    @Test
    void findsAPersistedUserTogetherWithItsRoles() {
        em.persist(new AppUser("reader", "hash", Set.of("USER", "LIBRARIAN")));
        em.flush();
        em.clear();                    // forget the entity so the query really goes to the database

        var found = repository.findByUsername("reader");

        assertThat(found).isPresent();
        assertThat(found.get().getRoles()).containsExactlyInAnyOrder("USER", "LIBRARIAN");
    }

    @Test
    void doesNotReturnUsersWhoseNameOnlyLooksSimilar() {
        em.persist(new AppUser("reader", "hash", Set.of("USER")));
        em.persist(new AppUser("reader2", "hash", Set.of("USER")));
        em.flush();
        em.clear();

        assertThat(repository.findByUsername("read")).isEmpty();           // no prefix matching
        assertThat(repository.findByUsername("READER")).isEmpty();         // exact, case-sensitive match
        assertThat(repository.findByUsername("reader"))
                .get().extracting(AppUser::getUsername).isEqualTo("reader");
    }

    @Test
    void usernameIsUniqueInTheDatabase() {
        em.persist(new AppUser("twin", "hash", Set.of("USER")));

        assertThatThrownBy(() -> {
            em.persist(new AppUser("twin", "other-hash", Set.of("USER")));
            em.flush();
        }).isInstanceOf(PersistenceException.class);
    }

    @Test
    void usersSeededByTheFlywayMigrationsAreVisible() {
        // V5 and V6 inserted these rows; the test did not
        assertThat(repository.findByUsername("librarian")).get()
                .satisfies(u -> assertThat(u.getRoles()).containsExactlyInAnyOrder("USER", "LIBRARIAN"));
    }
}
