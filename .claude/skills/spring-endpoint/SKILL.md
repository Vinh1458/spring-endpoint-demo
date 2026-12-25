---
name: spring-endpoint
description: Adds or changes a REST endpoint (create, read, update, delete, list/search), or a new
  entity behind one, in this Spring Boot project following the category/order patterns, with service
  and controller tests. Use when asked to add, extend or fix a CRUD or list endpoint. Not for security
  config, schema-only changes, refactors with no endpoint, or non-REST work.
hooks:
  PreToolUse:
    - matcher: "Edit|Write|NotebookEdit"
      hooks:
        - type: command
          command: 'bash "$CLAUDE_PROJECT_DIR/.claude/hooks/plan-gate.sh"'
---

# Adding or changing a REST endpoint

## 1. Check, then read only the reference that matches your task
First search the controllers for the mapping: if it already exists, the task is a change, not an add.
| Task | Reference |
|---|---|
| New entity | `Category`, `CategoryRepository`, `CategoryRequest` |
| Create / Read / Update / Delete | `CategoryController` → `CategoryService`: `create()` / `get()` / `update()` / `delete()` |
| List, no filters | `CategoryController.list()` → `CategoryService.list()` |
| Search | `OrderController.listOrders()` → `OrderService.listOrders()` → `OrderRepository.search()` |
| Tests | `CategoryServiceTest`, `CategoryControllerTest`, `OrderControllerTest`, `CategoryTransactionTest` |

## 2. Plan first
Do this before writing any code, tests included. One plan describes one endpoint; for several, repeat
these steps for each. Run the commands from the project root, each on its own.
1. Delete the old plan: `rm -f .claude/endpoint-plan.json`
2. Write a new `.claude/endpoint-plan.json` matching `.claude/plan.schema.json`. If a value is unknown,
   ask the user; never invent one.
3. Validate it before anything uses it:
   `python -m check_jsonschema --schemafile .claude/plan.schema.json .claude/endpoint-plan.json`
4. If it is invalid, fix the plan, never the schema, and validate again. If only an untrue value would
   pass, stop and ask. If the validator is missing, stop and report it (`pip install check-jsonschema`).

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

## 3. Rules
- Every response is `ApiResponse<T>`, errors included. If `GlobalExceptionHandler` doesn't map an error
  you produce (e.g. validation, bad path or query param), add a handler returning `ApiResponse.error(...)`.
- POST adds `@ResponseStatus(HttpStatus.CREATED)`; bodies are `@Valid @RequestBody <Entity>Request`.
- Logic lives in the service; the controller only delegates. Service write methods are `@Transactional`,
  so the change and its audit entry commit or roll back together.
- Lookups use `findByIdAndDeletedAtIsNull`, else `NotFoundException("<Entity> " + id + " not found")`.
  Check ids a request references (e.g. `categoryId`) the same way: missing or soft-deleted → 404 via
  `NotFoundException`, not 400. Lists exclude soft-deleted rows.
- Soft delete only: set `deletedAt`, never call `repository.delete*`.
- Audit every write: `auditLogService.record("CREATE"|"UPDATE"|"DELETE", "<Entity>", id, actor)`,
  where actor = `authentication.getName()`, passed from the controller.
- Delete is admin-only: `@PreAuthorize("hasRole('ADMIN')")`.
- Ask only about what the request, the code and these rules leave open (e.g. new field names, roles).

## 4. Tests
- Find the tests that already cover the endpoint at service and controller level. If a level has none,
  ask the user once whether they will write those. If yes, skip that level and say so in the report.
  If no, write them:
  - Service: `<Entity>ServiceTest` like `CategoryServiceTest`; write atomicity like `CategoryTransactionTest`
    (no class-level `@Transactional`, which would hide the rollback; clean up in `@AfterEach`).
  - Controller: `<Entity>ControllerTest` like `CategoryControllerTest` / `OrderControllerTest`. Cover
    success, 401, 403 where admin-only, 404, 400; assert the status and the `ApiResponse` body.
- Adding test methods or classes is fine, also to fill gaps in partial coverage. Never edit or delete
  existing test methods: if an intended behaviour change breaks one, stop and ask.

## 5. Verify and report
- Before implementing, run the tests for the new or changed behaviour: each should fail. One that
  passes proves nothing (e.g. 401 is checked before routing); tighten it or note it in the report.
- Run `./mvnw test`. If it fails, fix and re-run, at most 3 rounds; still failing: stop and report.
- Report: files changed, test results, assumptions made, and anything left for the user.
