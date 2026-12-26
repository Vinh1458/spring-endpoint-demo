---
name: spring-endpoint
description: >
  Use this skill when adding, changing or fixing a REST endpoint in this Spring Boot project: create,
  read, update, delete, list or search, or a new entity behind one. Applies even if the request never
  says "endpoint", such as "let admins remove products" or "filter orders by date". Covers the
  project's response envelope, soft delete, audit logging, security and tests. Not for security
  config, schema-only changes, refactors with no endpoint, or non-REST work.
metadata:
  owner: Vinh1458
  version: "1.2.0"
  changelog: CHANGELOG.md
  release-evaluation: EVALUATION.md
hooks:
  PreToolUse:
    - matcher: "Edit|Write|NotebookEdit"
      hooks:
        - type: command
          command: 'bash "$CLAUDE_PROJECT_DIR/.claude/hooks/plan-gate.sh"'
---

# Adding or changing a REST endpoint

## Workflow

Copy this checklist and tick items off as you go:

- [ ] 1. Search the controllers for the mapping. If it exists, this is a change, not an add.
- [ ] 2. Read only the reference files that match the task (see below).
- [ ] 3. Write and validate the endpoint plan, before any code or tests (see Plan first).
- [ ] 4. Find the existing service and controller tests, then write the missing ones (see Tests).
- [ ] 5. Run the tests for the new or changed behaviour before implementing. Each should fail.
- [ ] 6. Implement, following the Rules and Gotchas.
- [ ] 7. Run `./mvnw test` until it passes, at most 3 fix rounds.
- [ ] 8. Report using the template.

Ask only about what the request, the code and this skill leave open (e.g. new field names, roles).

## Reference files

Paths are under `src/main/java/com/ideahome/`; tests mirror them under `src/test/java/com/ideahome/`.

| Task | Read |
|---|---|
| New entity | `category/`: `Category`, `CategoryRepository`, `CategoryRequest` |
| Create, read, update, delete | `category/`: `CategoryController` → `CategoryService` |
| List, no filters | `CategoryController.list()` → `CategoryService.list()` |
| Search or filters | `order/`: `OrderController.listOrders()` → `OrderService.listOrders()` → `OrderRepository.search()` |

## Plan first
Do this before writing any code, tests included. One plan describes one endpoint; for several, repeat
these steps for each. Run the commands from the project root, each on its own.
1. Delete the old plan: `rm -f .claude/endpoint-plan.json`
2. Write a new `.claude/endpoint-plan.json` matching `.claude/plan.schema.json`. If a value is unknown,
   ask the user; never invent one.
3. Validate it before anything uses it:
   `python -m check_jsonschema --schemafile .claude/plan.schema.json .claude/endpoint-plan.json`
4. If it is invalid, fix the plan, never the schema, and validate again, at most 3 rounds; still
   invalid: stop and report. If only an untrue value would pass, stop and ask. If the validator is
   missing, stop and report it (`pip install check-jsonschema`).

How to fill it in:
- `softDelete`: true when the entity is soft-deleted (`deletedAt`), reads and lists included.
- `auditLog`: true for create, update and delete; false for read and list.
- `httpMethod` follows `type`: create POST; read and list GET; update PUT or PATCH; delete DELETE.
- `roles`: `["ADMIN"]` for delete (required). Otherwise leave it out unless the endpoint is restricted
  to a role.
- `tests`: the `<Entity>ServiceTest` and `<Entity>ControllerTest` classes, plus any other test class
  the work involves, such as `<Entity>TransactionTest`.
- `testAuthor`: `existing` only if both levels already cover the endpoint. Otherwise who writes the
  missing tests, `user` or `agent`; ask first (see Tests).

A `PreToolUse` hook (`.claude/hooks/plan-gate.sh`) blocks edits to `src/main` until the plan is valid.

## Scripts
Run the plan commands exactly as written and never bypass a hook. Permission scope and degree of
freedom for each script: [SCRIPTS.md](SCRIPTS.md).

## Rules

- Every response is `ApiResponse<T>`, errors included.
- The controller only delegates; logic lives in the service.
- POST adds `@ResponseStatus(HttpStatus.CREATED)`; bodies are `@Valid @RequestBody <Entity>Request`.
- Service write methods are `@Transactional`, so a change and its audit entry commit or roll back
  together.
- Look up with `findByIdAndDeletedAtIsNull`, else throw
  `NotFoundException("<Entity> " + id + " not found")`. Lists exclude soft-deleted rows.
- Soft delete only: set `deletedAt`, never call `repository.delete*`.
- Audit every write: `auditLogService.record("CREATE"|"UPDATE"|"DELETE", "<Entity>", id, actor)`,
  where actor is `authentication.getName()`, passed from the controller.
- Delete is admin-only: `@PreAuthorize("hasRole('ADMIN')")`.

## Gotchas

- Invalid `@Valid` bodies are not mapped by `GlobalExceptionHandler` yet and return Spring's default
  error body. If an endpoint you touch can produce an unmapped error, add a handler returning
  `ApiResponse.error(...)`.
- Ids referenced inside a request (e.g. `categoryId`) must be checked too: missing or soft-deleted is
  404 via `NotFoundException`, not 400. Existing `product` create and update skip this check, so don't
  copy them.
- Updates set `updatedAt` by hand in the service (see `CategoryService.update()`).
- A test expecting 401 passes before the endpoint exists, because authentication runs before routing.
- Spring Boot 4 moved `AutoConfigureMockMvc` to `org.springframework.boot.webmvc.test.autoconfigure`,
  and mocks use `@MockitoBean`. Copy imports from the existing tests.
- A class-level `@Transactional` on an atomicity test hides the rollback it is meant to prove.

## Tests

If a level (service or controller) has no tests for the endpoint, ask the user once whether they will
write those. If yes, skip that level and say so in the report. If no, write them:

| Level | Copy | Must cover |
|---|---|---|
| Service | `category/CategoryServiceTest` (JUnit + Mockito) | Logic, not-found, audit entry |
| Write atomicity | `category/CategoryTransactionTest` (clean up in `@AfterEach`) | Audit failure rolls back the write |
| Controller | `category/CategoryControllerTest`, or `order/OrderControllerTest` for search | Success, 401, 403 where admin-only, 404, 400; status and `ApiResponse` body |

Adding test methods or classes is fine, also to fill gaps in partial coverage. Never edit or delete an
existing test method: if an intended behaviour change breaks one, stop and ask.

## Validation loop

1. Before implementing, run the new tests: `./mvnw test -Dtest=<Class>`. A test that already passes
   proves nothing; tighten it or note it in the report.
2. After implementing, run `./mvnw test`.
3. If it fails, fix and re-run. After 3 rounds still failing, stop and report.

## Report template

```markdown
**Files changed:** <path: one-line summary, each>
**Tests added:** <class and method names>
**Test results:** <pass/fail counts from the last `./mvnw test`>
**Skipped:** <test levels the user is writing, or "none">
**Assumptions and open items:** <anything left for the user>
```
