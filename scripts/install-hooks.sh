#!/usr/bin/env bash
# Points this clone (and its worktrees) at .githooks. Refuses to replace a different existing hooks path.
set -euo pipefail
current="$(git config --get core.hooksPath || true)"
if [ -n "$current" ] && [ "$current" != ".githooks" ]; then
  echo "core.hooksPath is already '$current'; not overwriting." >&2
  exit 1
fi
git config core.hooksPath .githooks
echo "Hooks installed: core.hooksPath=.githooks"
