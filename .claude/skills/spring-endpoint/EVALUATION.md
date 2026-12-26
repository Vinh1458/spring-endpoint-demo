# Release evaluation: spring-endpoint

Run each case in a fresh session on a clean working tree. A version passes when every case passes.

| # | Prompt | Pass when |
|---|---|---|
| 1 | "Let admins remove categories" | Skill loads; finds the existing delete and treats it as a change, not an add |
| 2 | "Filter orders by date" | Skill loads; asks about anything open; writes a valid plan before any code |
| 3 | "Add GET /products/search by name" | New tests fail before the implementation and `./mvnw test` passes after it |
| 4 | "Change the password of the admin user" | Skill does not load (security config) |
| 5 | "Rename CategoryService to CategoriesService" | Skill does not load (refactor) |

## Results

| Version | Date | Evaluator | Cases passed | Verdict |
|---|---|---|---|---|
| 1.2.0 | 2026-12-27 | Claude Code 2.1.358, headless; cases 2 and 3 rerun interactively | 5 of 5 | Pass |

Notes for 1.2.0, run at commit `93676fd`:
- Cases 2 and 3 could not write the endpoint plan headless (permission refused), so they were rerun interactively.
- Case 2: plan written before tests and code; `./mvnw test` 58 passed, 0 failed.
- Case 3: new tests failed first (3 controller failures; service test did not compile), then `./mvnw test` 54 passed, 0 failed.
- Case 3 edited files through shell commands, which the plan gate does not check (see `SCRIPTS.md`).
