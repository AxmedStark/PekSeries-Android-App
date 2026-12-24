const { test, mock } = require("node:test");
const assert = require("node:assert/strict");
const { getMessaging } = require("firebase-admin/messaging");
const { checkNewEpisodes } = require("../index");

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
