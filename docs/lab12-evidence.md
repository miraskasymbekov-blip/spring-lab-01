# Lab 12 evidence — Miras Kassymbekov, IS-2301, variant 11

Variant 11: unit-test `TokenService`; branch to cover: *a token requested with an unknown scope*;
extra requirement: *an assertion on the decoded claims*; coverage reported for the package `kz.iitu.springlab.security`.

## 1. `./mvnw verify` (after the extra test of task 5)

```
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in kz.iitu.springlab.BookApiIntegrationTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0 -- in kz.iitu.springlab.security.TokenServiceTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 -- in kz.iitu.springlab.security.AppUserRepositoryTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0 -- in kz.iitu.springlab.web.BookControllerTest
[INFO] Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

(Before the extra test the same build reported `Tests run: 37, Failures: 0, Errors: 0, Skipped: 0`.)
Report: `target/site/jacoco/index.html`.

## 2. Coverage of `kz.iitu.springlab.security`, before and after the extra test

| | Instructions | Branches | Lines | `TokenService` branches |
|---|---|---|---|---|
| before | 532 / 551 (96 %) | 8 / 12 (66 %) | 99 / 101 | 6 / 8 (75 %) |
| after (`emptyScopeDefaultsToReadOnly`) | 535 / 551 (97 %) | 9 / 12 (75 %) | 99 / 101 | 7 / 8 (88 %) |

The line count does not move: the yellow line was already executed, only one way through its condition was taken.

## 3. The yellow line turning green — `TokenService.java`, line 49

```java
List<String> scopes = new ArrayList<>(requested.isEmpty() ? Set.of(READ) : requested);
```

| | JaCoCo says |
|---|---|
| before | yellow ◆ — "1 of 2 branches missed." (every test asked for scopes explicitly) |
| after  | green — "All 2 branches covered." |

The test that did it (`TokenServiceTest`):

```java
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
```

Screenshots of the class view: `docs/lab12-img/tokenservice-before.png`, `docs/lab12-img/tokenservice-after.png`.

## 4. A branch that is still uncovered

Line 45, `if (!user.isEnabled()) throw new IllegalStateException(...)`, is never taken (yellow, with the `throw` red).
It should be deleted, not tested: a disabled account is already rejected by the `AuthenticationManager` before `TokenService` is called from `/auth/login`,
and no code path can create a disabled `AppUser`, so the check is dead defensive code that could only be tested with reflection.

## 5. Docker

Docker Desktop was available, so no fallback was needed. The first run pulled `postgres:17-alpine` (6 min 41 s, 107 MB);
later runs start the container in about a second (`Container postgres:17-alpine started in PT0.87S`, then
`Database: jdbc:postgresql://localhost:.../test (PostgreSQL 17.12)` and `Successfully applied 6 migrations to schema "public"`).
H2 is used in exactly one place, said out loud: `@DataJpaTest` substitutes an embedded H2 (`AppUserRepositoryTest`); the integration test runs on real PostgreSQL.

## 6. Things to know

* Branch `lab12` was cut from `lab10`: the repository has no `lab11` branch, so a minimal lab 11 (`TokenService`, `/auth/login`, JWT filter chain for `/api/**`, problem-detail advice, Bean Validation on `Book`) was written as part of this work.
* The data slice tests `AppUserRepository.findByUsername`: there is no lab 8 `Book` query in this repository.
* Testcontainers 2.x renamed its artifacts (`testcontainers-postgresql`, `testcontainers-junit-jupiter`); Flyway needs `flyway-database-postgresql` for PostgreSQL.
