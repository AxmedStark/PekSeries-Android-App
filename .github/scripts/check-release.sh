#!/usr/bin/env bash
# Decides whether this commit may be released, before anything is built.
# Needs GH_TOKEN with read access to actions and checks, and a full git clone.
# Writes `status` and `user_fraction` for the Play upload to GITHUB_OUTPUT.
set -euo pipefail

ENVIRONMENT=play-store
REQUIRED_CHECKS=('Build, test and lint' 'Push job tests' 'detekt')

fail() {
  echo "::error::$1"
  exit 1
}

read_version() {
  sed -n "s/^VERSION_$1=\([0-9][0-9]*\).*/\1/p" version.properties
}

VERSION="$(read_version MAJOR).$(read_version MINOR).$(read_version PATCH)"

if [ "$GITHUB_REF_TYPE" = tag ] && [ "$GITHUB_REF_NAME" != "v$VERSION" ]; then
  fail "Tag $GITHUB_REF_NAME does not match version $VERSION in version.properties."
fi

grep -qF "## [$VERSION]" CHANGELOG.md || fail "CHANGELOG.md has no entry for $VERSION."

git merge-base --is-ancestor "$GITHUB_SHA" refs/remotes/origin/main ||
  fail "Commit $GITHUB_SHA is not on main. Release only merged code."

CHECKS="$(gh api "repos/$GITHUB_REPOSITORY/commits/$GITHUB_SHA/check-runs?per_page=100" \
  --jq '.check_runs[] | select(.app.slug == "github-actions") | "\(.name)=\(.conclusion // "")"')"
for check in "${REQUIRED_CHECKS[@]}"; do
  grep -qxF "$check=success" <<< "$CHECKS" ||
    fail "'$check' did not pass on this commit, or is still running. Wait for CI, then re-run this job."
done

# GitHub creates a missing environment by itself, without any approval rule.
# Without this check the upload would then start with nobody asked.
REVIEWERS="$(gh api "repos/$GITHUB_REPOSITORY/environments/$ENVIRONMENT" \
  --jq '[.protection_rules[]? | select(.type == "required_reviewers") | .reviewers[]] | length')" || REVIEWERS=0
[ "$REVIEWERS" -gt 0 ] ||
  fail "Environment '$ENVIRONMENT' needs approval: add a required reviewer under Settings > Environments."

STATUS=completed
FRACTION=
if [ "$TRACK" = production ]; then
  if ! [[ "$ROLLOUT" =~ ^[0-9]{1,3}$ ]] || ((10#$ROLLOUT < 1 || 10#$ROLLOUT > 100)); then
    fail "Rollout must be a whole number from 1 to 100, not '$ROLLOUT'."
  fi
  if ((10#$ROLLOUT < 100)); then
    STATUS=inProgress
    FRACTION="$(printf '0.%02d' "$((10#$ROLLOUT))")"
  fi
fi

{
  echo "status=$STATUS"
  echo "user_fraction=$FRACTION"
} >> "$GITHUB_OUTPUT"
echo "Version $VERSION may go to '$TRACK' (status $STATUS${FRACTION:+, share $FRACTION})."
