#!/usr/bin/env bash
# Run once by the project owner in Google Cloud Shell, never in CI:
#   bash .github/scripts/setup-firebase-deploy.sh <project-id>
# Lets the `firebase` environment of this repo deploy the push job and
# the Firestore rules without a key. Safe to run again.
set -euo pipefail

PROJECT="${1:?Usage: setup-firebase-deploy.sh <project-id>}"
REPOSITORY_ID=1144402085 # AxmedStark/PekSeries-Android-App, stays the same after a rename
POOL=github
PROVIDER=pekseries
ACCOUNT="functions-deploy@$PROJECT.iam.gserviceaccount.com"
NUMBER="$(gcloud projects describe "$PROJECT" --format='value(projectNumber)')"

gcloud services enable iamcredentials.googleapis.com sts.googleapis.com --project "$PROJECT"

gcloud iam service-accounts describe "$ACCOUNT" --project "$PROJECT" > /dev/null 2>&1 || {
  gcloud iam service-accounts create functions-deploy --project "$PROJECT" --display-name 'Push job deploy from GitHub'
  sleep 15 # a new account is not visible to the commands below right away
}

for role in roles/cloudfunctions.admin roles/cloudscheduler.admin roles/firebase.viewer roles/firebaserules.admin; do
  gcloud projects add-iam-policy-binding "$PROJECT" --member "serviceAccount:$ACCOUNT" \
    --role "$role" --condition None --quiet > /dev/null
done

# The function runs as the compute account; the Firebase CLI also checks the App Engine one.
for runtime in "$NUMBER-compute@developer.gserviceaccount.com" "$PROJECT@appspot.gserviceaccount.com"; do
  gcloud iam service-accounts add-iam-policy-binding "$runtime" --project "$PROJECT" \
    --member "serviceAccount:$ACCOUNT" --role roles/iam.serviceAccountUser --quiet > /dev/null
done

gcloud iam workload-identity-pools describe "$POOL" --project "$PROJECT" --location global > /dev/null 2>&1 ||
  gcloud iam workload-identity-pools create "$POOL" --project "$PROJECT" --location global --display-name GitHub

gcloud iam workload-identity-pools providers describe "$PROVIDER" --project "$PROJECT" --location global \
  --workload-identity-pool "$POOL" > /dev/null 2>&1 ||
  gcloud iam workload-identity-pools providers create-oidc "$PROVIDER" --project "$PROJECT" --location global \
    --workload-identity-pool "$POOL" --issuer-uri https://token.actions.githubusercontent.com \
    --attribute-mapping 'google.subject=assertion.sub,attribute.repository_id=assertion.repository_id' \
    --attribute-condition "assertion.repository_id == '$REPOSITORY_ID' && assertion.environment == 'firebase' && assertion.ref == 'refs/heads/main'"

gcloud iam service-accounts add-iam-policy-binding "$ACCOUNT" --project "$PROJECT" \
  --role roles/iam.workloadIdentityUser --quiet > /dev/null \
  --member "principalSet://iam.googleapis.com/projects/$NUMBER/locations/global/workloadIdentityPools/$POOL/attribute.repository_id/$REPOSITORY_ID"

# Without a cleanup policy the CLI reports an error after every CI deploy.
# us-central1 is the default region, which the push job uses.
firebase functions:artifacts:setpolicy --project "$PROJECT" --location us-central1 --force ||
  echo 'Could not set the cleanup policy. Run the firebase command above by hand after a first deploy.'

echo
echo 'Add these under Settings > Environments > firebase > Environment variables:'
echo "GCP_WORKLOAD_IDENTITY_PROVIDER = projects/$NUMBER/locations/global/workloadIdentityPools/$POOL/providers/$PROVIDER"
echo "GCP_DEPLOY_SERVICE_ACCOUNT = $ACCOUNT"
