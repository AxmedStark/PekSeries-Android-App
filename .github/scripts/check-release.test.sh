#!/usr/bin/env bash
# Tests for check-release.sh. Runs it in a throwaway repo with a fake `gh`.
set -uo pipefail

SCRIPT="$(cd "$(dirname "$0")" && pwd)/check-release.sh"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
FAILED=0

mkdir -p "$WORK/bin" "$WORK/repo"
cat > "$WORK/bin/gh" <<'FAKE'
#!/usr/bin/env bash
case "$*" in
  *check-runs*) printf '%s\n' "$FAKE_CHECKS" ;;
  *environments*) [ "$FAKE_REVIEWERS" = missing ] && exit 1; printf '%s\n' "$FAKE_REVIEWERS" ;;
esac
FAKE
chmod +x "$WORK/bin/gh"

cd "$WORK/repo" || exit 1
git init -q -b main
git config user.name test
git config user.email test@example.com
git config commit.gpgsign false
printf 'VERSION_MAJOR=1\nVERSION_MINOR=2\nVERSION_PATCH=3\nVERSION_BUILD=0\n' > version.properties
printf '# Changelog\n\n## [1.2.3] - 2026-01-01\n' > CHANGELOG.md
git add . && git commit -qm main
git update-ref refs/remotes/origin/main HEAD
MAIN_SHA="$(git rev-parse HEAD)"
git commit -q --allow-empty -m 'not on main'
OTHER_SHA="$(git rev-parse HEAD)"
git checkout -q "$MAIN_SHA"

GREEN=$'detekt=success\nPush job tests=success\nBuild, test and lint=success'

# run <expected exit> <expected text> <name> [VAR=value ...]
run() {
  local expected="$1" text="$2" name="$3" output code
  shift 3
  : > "$WORK/out"
  output="$(env PATH="$WORK/bin:$PATH" GITHUB_REPOSITORY=o/r GITHUB_SHA="$MAIN_SHA" \
    GITHUB_REF_TYPE=tag GITHUB_REF_NAME=v1.2.3 GITHUB_OUTPUT="$WORK/out" \
    TRACK=internal ROLLOUT=10 FAKE_CHECKS="$GREEN" FAKE_REVIEWERS=1 "$@" bash "$SCRIPT" 2>&1)"
  code=$?
  output="$output"$'\n'"$(cat "$WORK/out")"
  if [ "$code" = "$expected" ] && grep -qF -- "$text" <<< "$output"; then
    echo "ok   $name"
  else
    echo "FAIL $name (exit $code, wanted $expected and '$text')"
    echo "$output"
    FAILED=1
  fi
}

run 0 'status=completed' 'a good tag goes to internal in full'
run 0 'status=inProgress' 'production is a staged rollout' TRACK=production
run 0 'user_fraction=0.10' 'production starts at the chosen share' TRACK=production
run 0 'user_fraction=0.05' 'a single-digit share is a fraction of 100' TRACK=production ROLLOUT=5
run 0 'status=completed' 'production at 100 is a full release' TRACK=production ROLLOUT=100
run 0 'status=completed' 'a manual run needs no tag' GITHUB_REF_TYPE=branch GITHUB_REF_NAME=main
run 1 'not on main' 'a commit outside main is refused' GITHUB_SHA="$OTHER_SHA"
run 1 'does not match' 'a tag for another version is refused' GITHUB_REF_NAME=v1.2.4
run 1 'did not pass' 'a failed check is refused' FAKE_CHECKS="${GREEN/tests=success/tests=failure}"
run 1 'did not pass' 'a check still running is refused' FAKE_CHECKS="${GREEN/lint=success/lint=}"
run 1 'did not pass' 'a missing check is refused' FAKE_CHECKS='detekt=success'
run 1 'approval' 'no environment is refused' FAKE_REVIEWERS=missing
run 1 'approval' 'an environment without a reviewer is refused' FAKE_REVIEWERS=0
run 1 'Rollout' 'a rollout of 0 is refused' TRACK=production ROLLOUT=0
run 1 'Rollout' 'a rollout over 100 is refused' TRACK=production ROLLOUT=101
run 1 'Rollout' 'a rollout that is not a number is refused' TRACK=production ROLLOUT=ten

printf '# Changelog\n' > CHANGELOG.md
run 1 'CHANGELOG.md' 'a version without a changelog entry is refused'

exit "$FAILED"
