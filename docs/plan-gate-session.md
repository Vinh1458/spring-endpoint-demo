# Session notes: endpoint plan gate (2026-12-25)

A written record of the Claude Code conversation behind this change. It is a summary, not the raw
transcript.

## What was asked

1. Add a JSON schema for endpoint plans and review whether it fits the current code.
2. Stop `endpoint-implementer` from editing `src/main` until a plan passes the schema.
3. Add to the skill: before writing code, delete any old `.claude/endpoint-plan.json`, write a new one,
   validate it with `check-jsonschema`, fix the plan and never the schema, and ask about unknown
   values instead of inventing them. Keep the schema and hook in separate files.
4. Explain the schema gaps in more detail.
5. Tighten the schema, and say whether the test class naming rule is a good idea.
6. Loosen that naming rule.
7. Push everything, including the conversation context.

## What changed

- `.claude/plan.schema.json`: the supplied schema, later tightened.
  - `httpMethod` must match `type`: create POST; read and list GET; update PUT or PATCH; delete DELETE.
  - Delete plans require `"roles": ["ADMIN"]`.
  - `tests` accepts any name ending in `Test`, and still needs at least one `ServiceTest` and one
    `ControllerTest`.
- `.claude/hooks/plan-gate.sh`: blocks Edit/Write under `src/main` until the plan validates, and blocks
  edits to the schema.
- `.claude/hooks/mvnw-only.sh`: also allows the exact delete and validate commands.
- `spring-endpoint` skill: new "Plan first" step, and registers the gate.
- `endpoint-implementer` agent: registers the gate and documents the two extra commands. This file also
  carries an earlier uncommitted edit that preloads the skill.
- `CLAUDE.md`: describes the setup.

## Remaining gaps

- The schema checks the plan, not the code. A plan can declare `ADMIN` while the code omits
  `@PreAuthorize`.
- It does not check that test classes exist. There is no `OrderServiceTest` yet.
- One `testAuthor` cannot describe different authors for the service and controller levels.
- Nothing records the `categoryId` existence check that `ProductService` still lacks.
- `entity`, `path` and test names are not checked against each other.

## Limits of the gate

- Shell commands in the main session can still write to `src/main`.
- A valid plan left from an earlier task passes; the skill's delete step is what prevents that.
- Every machine needs `pip install check-jsonschema`, or all `src/main` edits are blocked.

## Verification

- The hooks passed simulated tool calls, run before the schema was tightened.
- The schema rules were tested with the Python `jsonschema` library.
- Not yet tried in a live Claude Code session. No Java changed, so `./mvnw test` was not run.
