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

## Claude Code setup

- Skill `spring-endpoint` (`.claude/skills/spring-endpoint/SKILL.md`): checklist for adding/changing endpoints.
- Subagent `endpoint-implementer` (`.claude/agents/endpoint-implementer.md`, model `sonnet`): implements endpoints by following the skill. It can't ask the user directly, so it stops and returns questions; resume it with the answer.
- Its `PreToolUse` hook (`.claude/hooks/mvnw-only.sh`) only lets it run a single `./mvnw` command, plus the two exact endpoint-plan commands (delete, validate); git, other deletes, network calls and chained commands are blocked. That hook applies to the subagent only, not the main session.
- Plan gate (`.claude/hooks/plan-gate.sh`, declared by both the skill and the subagent): blocks Edit/Write under `src/main` until `.claude/endpoint-plan.json` validates against `.claude/plan.schema.json`. Needs `pip install check-jsonschema`.

## Current state

- `category` package — full CRUD, soft delete, audit on every write, transactional writes. The pattern to copy.
- `product` package — full CRUD. `DELETE /products/{id}` was built by the `endpoint-implementer` subagent (it was the showcase task for both the skill and the agent). All product writes are `@Transactional` (made so by the subagent). Known gap: `create()`/`update()` don't check that `categoryId` exists and isn't soft-deleted (the skill says that should be a 404).
- `order` package — `GET /orders` with optional `status` / `customerName` filters only; orders have no create/update/delete endpoints.
