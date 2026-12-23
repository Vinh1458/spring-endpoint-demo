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

Reference implementation: `com.ideahome.category.*` for CRUD, `com.ideahome.order.*` for list/search. The `spring-endpoint` skill (`.claude/skills/spring-endpoint/SKILL.md`) turns these into a checklist. Every endpoint should follow the same shape:

- Every response is `ApiResponse<T>` (`common/ApiResponse.java`): `{ success, message, data }`, errors included. `GlobalExceptionHandler` maps `NotFoundException` → 404, `AccessDeniedException` → 403 and unconvertible path/query params → 400. Invalid request bodies (`@Valid`) are not mapped yet and still return Spring's default error body.
- Delete is always a soft delete: set `deletedAt`, never remove the row. Repositories expose `findAllByDeletedAtIsNull` / `findByIdAndDeletedAtIsNull`. A missing-or-already-deleted lookup throws `NotFoundException`.
- Every write (create, update, delete) writes an audit entry: `AuditLogService.record(action, entityType, entityId, actor)`, action = `CREATE`/`UPDATE`/`DELETE`, actor = the authenticated username passed from the controller.
- Service write methods are `@Transactional`, so a change and its audit entry commit or roll back together.
- Delete endpoints are admin-only: `@PreAuthorize("hasRole('ADMIN')")` on the controller method.
- In-memory users (`config/SecurityConfig.java`): `admin`/`admin123` (ROLE_ADMIN), `user`/`user123` (ROLE_USER).
- Table names are plural (`categories`, `products`, `orders`, `audit_logs`); H2 console at `/h2-console`, JDBC URL `jdbc:h2:mem:ideahome`, user `sa`, no password.

## Tests

- Controller tests: `@SpringBootTest` + `@AutoConfigureMockMvc` + `@Transactional` + `@WithMockUser`, see `CategoryControllerTest`, `OrderControllerTest`.
- Service tests: plain JUnit + Mockito, no Spring context, see `CategoryServiceTest`.
- Write-atomicity tests: `CategoryTransactionTest` — deliberately not `@Transactional` (it would hide the rollback), mocks `AuditLogService` to fail and cleans up in `@AfterEach` because the in-memory DB is shared.

## Current state

- `category` package — full CRUD, soft delete, audit on every write, transactional writes. The pattern to copy.
- `product` package — full CRUD. `DELETE /products/{id}` was added with the `spring-endpoint` skill (showcase task). Known gap: `ProductService.create()`/`update()` are not `@Transactional` yet.
- `order` package — `GET /orders` with optional `status` / `customerName` filters only; orders have no create/update/delete endpoints.
