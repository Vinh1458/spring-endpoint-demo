# IdeaHome

Spring Boot REST API (Java 17, Maven). Sandbox project for practicing Claude Code skills/agents.

## Build & test

- Run tests: `./mvnw test`
- Run the app: `./mvnw spring-boot:run`
- Build a jar: `./mvnw clean package`

## Stack

- Java 17, Spring Boot 4.2.1, Maven (wrapper committed — no local Maven install needed)
- Spring Web MVC, Spring Data JPA, Spring Security (HTTP Basic + method security via `@PreAuthorize`), Bean Validation
- H2 in-memory database, resets on every run — no setup needed
- Lombok for boilerplate (`@Getter`/`@Setter`/`@NoArgsConstructor`)

## Conventions

Reference implementation: `com.ideahome.category.*` and `CategoryControllerTest`. Every endpoint should follow the same shape:

- Every endpoint returns `ApiResponse<T>` (`common/ApiResponse.java`): `{ success, message, data }`.
- Delete is always a soft delete: set `deletedAt`, never remove the row. Repositories expose `findAllByDeletedAtIsNull` / `findByIdAndDeletedAtIsNull`. A missing-or-already-deleted lookup throws `NotFoundException`, which `GlobalExceptionHandler` turns into a 404.
- Every delete writes an audit entry: `AuditLogService.record(action, entityType, entityId, actor)`, actor = the authenticated username.
- Delete endpoints are admin-only: `@PreAuthorize("hasRole('ADMIN')")` on the controller method.
- In-memory users (`config/SecurityConfig.java`): `admin`/`admin123` (ROLE_ADMIN), `user`/`user123` (ROLE_USER).
- Controller tests: `@SpringBootTest` + `@AutoConfigureMockMvc` + `@WithMockUser`, see `category/CategoryControllerTest.java`.

## Current state

- `category` package — full CRUD including soft delete + audit log. This is the pattern to copy.
- `product` package — GET/POST/PUT are implemented. **`DELETE /products/{id}` is intentionally missing.** Adding it is the showcase task for the `spring-endpoint` skill/agent exercise.
