#!/usr/bin/env bash
# Fails unless the given GitHub environment has a required reviewer.
# GitHub creates a missing environment by itself, without any approval rule.
# Without this check a job that uses one would then start with nobody asked.
# Needs GH_TOKEN with read access to actions.
set -euo pipefail

ENVIRONMENT="$1"

REVIEWERS="$(gh api "repos/$GITHUB_REPOSITORY/environments/$ENVIRONMENT" \
  --jq '[.protection_rules[]? | select(.type == "required_reviewers") | .reviewers[]] | length')" || REVIEWERS=0
if [ "$REVIEWERS" -eq 0 ]; then
  echo "::error::Environment '$ENVIRONMENT' needs approval: add a required reviewer under Settings > Environments."
  exit 1
fi
