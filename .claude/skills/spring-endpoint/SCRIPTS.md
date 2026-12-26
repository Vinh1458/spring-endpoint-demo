# Scripts and permissions: spring-endpoint

Degree of freedom: **low** = run exactly as written, **medium** = follow the pattern and adjust
parameters, **high** = choose the approach.

| Script or command | Permission scope | Freedom |
|---|---|---|
| `.claude/hooks/plan-gate.sh` | Reads the tool call, plan and schema; runs the validator; writes nothing. Blocks edits to the schema, and to `src/main` without a valid plan | Low: runs automatically, never bypass it |
| `.claude/hooks/mvnw-only.sh` (`endpoint-implementer` subagent only) | Reads the command; writes nothing. Allows one `./mvnw` command or the two plan commands below | Low: runs automatically, never bypass it |
| `rm -f .claude/endpoint-plan.json` | Deletes that one file | Low: exact command |
| `python -m check_jsonschema --schemafile .claude/plan.schema.json .claude/endpoint-plan.json` | Reads the plan and schema | Low: exact command |
| `./mvnw test` | Runs the build and project code; can write files and use the network | Medium: may add `-Dtest=<Class>` |

## Limits
- `plan-gate.sh` only checks the Edit, Write and NotebookEdit tools, so a shell command can still
  change `src/main`.
- `mvnw-only.sh` limits which command is typed, not what Maven then does. Code in a test can do
  anything the user account can.

Update this file when a script or command is added or changed.
