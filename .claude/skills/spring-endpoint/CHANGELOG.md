# Changelog: spring-endpoint

Owner: Vinh1458

For each release: raise `metadata.version` in `SKILL.md`, add an entry here and record the result in
`EVALUATION.md`. Major = behaviour that breaks existing use, minor = new or changed steps and rules,
patch = wording only.

## 1.2.0 (2026-12-27)
- Restructured into a workflow checklist, reference table, rules, gotchas and report template.
- Rewrote the description so requests that never say "endpoint" also match.
- Added owner, version, changelog and release evaluation.
- Documented the permission scope and degree of freedom of each script in `SCRIPTS.md`.
- Limited the plan validation loop to 3 rounds.

## 1.1.0 (2026-12-25)
- Added the endpoint plan step and the plan gate hook on `src/main` edits.

## 1.0.0 (2026-12-23)
- First version.

Versions 1.0.0 to 1.2.0 were numbered afterwards, from git history.
