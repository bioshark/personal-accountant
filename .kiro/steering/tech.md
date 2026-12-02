# Tech Stack

- Java 25, Spring Boot 4.1 (starters: webmvc, data-jpa, jooq, flyway, thymeleaf; module `spring-boot-h2console`), Maven wrapper (`./mvnw`).
  Boot 4 is modular: Flyway and the H2 console only auto-configure with their Boot modules, not with the plain `flyway-core` / `h2` jars.
- Jackson 3 (`tools.jackson.*`, e.g. `JsonMapper`); the Jackson 2 `com.fasterxml.jackson.databind.ObjectMapper` is no longer a bean.
- H2 2.4 file database (`./data/personal-accountant` in dev). Schema owned by Flyway (`src/main/resources/db/migration`, V1–V5);
  Hibernate runs with `ddl-auto=validate`.
- jOOQ `DSLContext` used manually in `CategoryService` (no codegen yet).
- Thymeleaf + Bootstrap 5.3 (CDN) for the UI; small REST API under `/v1/accountant/expenses`.
- Tests: JUnit 5, AssertJ, Mockito, Spring `@SpringBootTest` / `@WebMvcTest` (`org.springframework.boot.webmvc.test.autoconfigure`, from
  `spring-boot-starter-webmvc-test`). Test profile disables Flyway and uses `create-drop`
  (`src/test/resources/application.properties`).
- Virtual threads via `spring.threads.virtual.enabled=true` (no custom executor config).

## Commands

| Task                                | Command                                                                                                                    |
|-------------------------------------|----------------------------------------------------------------------------------------------------------------------------|
| Build jar                           | `./mvnw -q -DskipTests package`                                                                                            |
| Run tests                           | `./mvnw test -Dtest='!PersonalAccountantApplicationTests#mainMethodRuns'` (that test fails while IntelliJ holds port 8080) |
| Run app                             | IntelliJ run config, or `./mvnw spring-boot:run`                                                                           |
| Scratch DB for authoring migrations | `./mvnw spring-boot:run -Dspring-boot.run.profiles=scratch`; reset with `./scripts/scratch-reset.sh`                       |
| Java for running jars               | `/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home/bin/java` (the jenv shim is unreliable)                    |

## Release

`./mvnw release:prepare release:perform` prompts for the release and next snapshot versions, commits, tags `vX.Y.Z`, bumps to the next
snapshot and pushes. Non-interactive: `./mvnw release:prepare -DreleaseVersion=1.0.0 -DdevelopmentVersion=1.0.1-SNAPSHOT`.

The production install is `/Users/sovarszkir/dev/personal/pac` (`bin/pac.sh`, `data/`, versioned jars; alias `pac`). The owner releases
and deploys himself.
