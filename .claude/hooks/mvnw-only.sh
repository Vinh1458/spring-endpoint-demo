#!/usr/bin/env bash
# PreToolUse guard for the endpoint-implementer subagent: allow only a single ./mvnw command.
# Exit 2 blocks the call; stderr is shown to the agent.
input=$(cat)
cmd=$(printf '%s' "$input" | python -c 'import json,sys; print(json.load(sys.stdin).get("tool_input",{}).get("command",""))')

case "$cmd" in
  *'&'*|*';'*|*'|'*|*'`'*|*'$('*|*'>'*|*'<'*|*$'\n'*|*$'\r'*)
    echo "Blocked: chaining, pipes or redirects are not allowed. Run one ./mvnw command." >&2; exit 2 ;;
esac
if [[ "$cmd" =~ ^[[:space:]]*(\./mvnw|\./mvnw\.cmd|mvnw)([[:space:]]|$) ]]; then
  exit 0
fi
echo "Blocked: this agent may only run ./mvnw (e.g. ./mvnw test). Got: $cmd" >&2
exit 2
