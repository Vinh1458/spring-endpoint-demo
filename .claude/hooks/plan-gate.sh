#!/usr/bin/env bash
# PreToolUse guard for Edit/Write: no edits under src/main until .claude/endpoint-plan.json
# validates against .claude/plan.schema.json. The schema itself may not be edited.
# Exit 2 blocks the call; stderr is shown to the agent. Anything unexpected also blocks.
root=$(cd "$(dirname "$0")/../.." && pwd) || exit 2

python -c '
import json, os, subprocess, sys

def block(message):
    print("Blocked: " + message, file=sys.stderr)
    sys.exit(2)

try:
    root = os.path.realpath(sys.argv[1])
    data = json.load(sys.stdin)
    tool_input = data.get("tool_input", {})
    target = tool_input.get("file_path") or tool_input.get("notebook_path")
    if not target:
        block("no file path in the tool call.")
    target = os.path.realpath(os.path.join(data.get("cwd") or root, target))
    try:
        rel = os.path.normcase(os.path.relpath(target, root)).replace(os.sep, "/")
    except ValueError:  # different drive, so outside the project
        sys.exit(0)

    if rel == ".claude/plan.schema.json":
        block("never change the schema. Fix .claude/endpoint-plan.json instead.")
    if rel != "src/main" and not rel.startswith("src/main/"):
        sys.exit(0)

    plan = os.path.join(root, ".claude", "endpoint-plan.json")
    schema = os.path.join(root, ".claude", "plan.schema.json")
    if not os.path.isfile(plan):
        block("write .claude/endpoint-plan.json (matching .claude/plan.schema.json) before editing src/main.")
    result = subprocess.run(
        [sys.executable, "-m", "check_jsonschema", "--schemafile", schema, plan],
        capture_output=True, text=True)
    if result.returncode != 0:
        block("endpoint plan did not validate. Fix the plan, never the schema.\n"
              + result.stdout + result.stderr)
except SystemExit:
    raise
except Exception as error:
    block("plan gate failed: " + repr(error))
' "$root" || exit 2
