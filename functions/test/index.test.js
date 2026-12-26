const { test, mock } = require("node:test");
const assert = require("node:assert/strict");
const { getMessaging } = require("firebase-admin/messaging");
const { readFileSync } = require("node:fs");
const { join } = require("node:path");
const { checkNewEpisodes } = require("../index");
const { ALERT, LAST_REPEAT_MS } = require("../episodes");

// Runs the deployed function with the real firebase-admin, so an update that
// changes its API fails here and not in production.
test("the scheduled function sends through firebase-admin", async () => {
    ["log", "warn", "error"].forEach((level) => mock.method(console, level, () => {}));
    const episode = {
        id: 1, airstamp: "2026-12-24T19:30:00Z", season: 1, number: 2, name: "Pilot", show: { id: 10, name: "Show" },
    };
    mock.method(globalThis, "fetch", async () => new Response(JSON.stringify([episode])));
    const send = mock.method(getMessaging(), "send", async () => "message-id");

    await checkNewEpisodes.run({ scheduleTime: "2026-12-24T20:00:00Z" });

    assert.equal(send.mock.callCount(), 1);
});

test("a failed run is repeated, and the last repeat ends before the next hour", () => {
    const { scheduleTrigger, timeoutSeconds } = checkNewEpisodes.__endpoint;
    const { retryCount, minBackoffSeconds, maxBackoffSeconds, maxDoublings } = scheduleTrigger.retryConfig;
    assert.ok(retryCount >= 3);

    // Google skips the next hourly run if the repeats of this one are not done by then.
    let end = timeoutSeconds;
    for (let i = 0; i < retryCount; i++) {
        const pause = minBackoffSeconds * 2 ** Math.min(i, maxDoublings);
        end += Math.min(pause, maxBackoffSeconds) + timeoutSeconds;
    }
    assert.ok(end < 60 * 60, `the last repeat can end after ${end} s`);
});

test("only the last repeat starts after LAST_REPEAT_MS", () => {
    const { scheduleTrigger, timeoutSeconds } = checkNewEpisodes.__endpoint;
    const { retryCount, minBackoffSeconds, maxBackoffSeconds, maxDoublings } = scheduleTrigger.retryConfig;
    const pauses = Array.from({ length: retryCount }, (_, i) =>
        Math.min(minBackoffSeconds * 2 ** Math.min(i, maxDoublings), maxBackoffSeconds));
    const sum = (numbers) => numbers.reduce((a, b) => a + b, 0);

    const lastEarliest = sum(pauses);
    const secondLastLatest = sum(pauses.slice(0, -1)) + (retryCount - 1) * timeoutSeconds;
    assert.ok(secondLastLatest * 1000 < LAST_REPEAT_MS, `the second to last can start after ${secondLastLatest} s`);
    assert.ok(LAST_REPEAT_MS < lastEarliest * 1000, `the last can start after ${lastEarliest} s`);
});

test("the alert in Google Cloud looks for what the job writes", () => {
    const script = readFileSync(join(__dirname, "../../.github/scripts/setup-push-alert.sh"), "utf8");
    assert.ok(script.includes(`jsonPayload.alert="${ALERT}"`));
    // Google names the service after the function, in lower case.
    assert.ok(script.includes('resource.labels.service_name="checknewepisodes"'));
});
