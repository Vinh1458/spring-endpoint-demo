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
| 1.2.0 | | | | Not evaluated |
