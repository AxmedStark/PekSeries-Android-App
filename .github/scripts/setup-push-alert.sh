#!/usr/bin/env bash
# Run once by the project owner in Google Cloud Shell, never in CI:
#   bash .github/scripts/setup-push-alert.sh <project-id> [email]
# Sends an email when the push job loses notifications or stops running. Without
# an email address it uses the signed-in account. Safe to run again.
set -euo pipefail

PROJECT="${1:?Usage: setup-push-alert.sh <project-id> [email]}"
EMAIL="${2:-$(gcloud config get-value account 2> /dev/null)}"
FILE="$(mktemp)"
trap 'rm -f "$FILE"' EXIT

gcloud services enable monitoring.googleapis.com --project "$PROJECT"

CHANNEL="$(gcloud beta monitoring channels list --project "$PROJECT" \
  --filter "type=email AND labels.email_address=\"$EMAIL\"" --format 'value(name)' --limit 1)"
[ -n "$CHANNEL" ] || CHANNEL="$(gcloud beta monitoring channels create --project "$PROJECT" --type email \
  --display-name 'PekSeries alerts' --channel-labels "email_address=$EMAIL" --format 'value(name)')"

# Reads a policy from stdin and creates it, or updates the one with the same name.
save_policy() {
  local name="$1" existing
  printf 'displayName: "%s"\ncombiner: OR\nnotificationChannels: ["%s"]\n' "$name" "$CHANNEL" > "$FILE"
  cat >> "$FILE"
  existing="$(gcloud monitoring policies list --project "$PROJECT" \
    --filter "displayName=\"$name\"" --format 'value(name)' --limit 1)"
  if [ -n "$existing" ]; then
    echo "name: $existing" >> "$FILE"
    gcloud monitoring policies update "$existing" --project "$PROJECT" --policy-from-file "$FILE" > /dev/null
  else
    gcloud monitoring policies create --project "$PROJECT" --policy-from-file "$FILE" > /dev/null
  fi
  echo "Ready: $name"
}

# Written by reportLost in functions/episodes.js.
save_policy 'PekSeries: notifications lost' << 'POLICY'
documentation:
  mimeType: text/markdown
  content: >-
    The push job could not announce some episodes. The log entry says why:
    sending failed, or TVMaze did not give its schedule in time.
    They are not sent later.
conditions:
  - displayName: The push job reports lost notifications
    conditionMatchedLog:
      filter: severity>=ERROR AND jsonPayload.alert="notifications-lost"
alertStrategy:
  notificationRateLimit:
    period: 10800s
  autoClose: 1800s
POLICY

# A run is one request, and only a good run answers with 200. 114 minutes and one
# more are longer than the gap after an hour that needed its last repeat, and
# shorter than the gap after an hour without any good run.
save_policy 'PekSeries: push job does not run' << 'POLICY'
documentation:
  mimeType: text/markdown
  content: >-
    The push job has not finished a run for almost two hours, so new episodes
    are not announced. Look at the log of checkNewEpisodes, the last deploy
    and Cloud Scheduler.
conditions:
  - displayName: No good run for almost two hours
    conditionThreshold:
      filter: >-
        resource.type="cloud_run_revision"
        AND resource.labels.service_name="checknewepisodes"
        AND metric.type="run.googleapis.com/request_count"
        AND metric.labels.response_code="200"
      aggregations:
        - alignmentPeriod: 6840s
          perSeriesAligner: ALIGN_SUM
          crossSeriesReducer: REDUCE_SUM
      comparison: COMPARISON_LT
      thresholdValue: 1
      duration: 60s
      evaluationMissingData: EVALUATION_MISSING_DATA_ACTIVE
POLICY

# A new alert misses entries in its first minutes, so the test is repeated. The
# rate limit above keeps it to one email.
echo "Sending a test every 3 minutes, for 15 minutes. Press Ctrl+C once the email has reached $EMAIL."
for _ in 1 2 3 4 5; do
  sleep 180
  gcloud logging write push-alert-test --project "$PROJECT" --severity ERROR --payload-type json \
    '{"alert": "notifications-lost", "message": "Test of the push job alert, nothing is wrong"}'
done
echo "Done. If no email came, look at Monitoring > Alerting in the Google Cloud console."
