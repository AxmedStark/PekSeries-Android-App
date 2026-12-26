const { test, beforeEach, afterEach, mock } = require("node:test");
const assert = require("node:assert/strict");
const { notifyNewEpisodes } = require("../episodes");

const SCHEDULED = "2026-12-24T20:00:00Z";

beforeEach(() => {
    mock.timers.enable({ apis: ["Date"], now: new Date(SCHEDULED) });
    ["log", "warn", "error"].forEach((level) => mock.method(console, level, () => {}));
});
afterEach(() => {
    mock.timers.reset();
    mock.restoreAll();
});

const tvEpisode = (id, airstamp, extra = {}) => ({
    id, airstamp, season: 1, number: 2, name: "Pilot", show: { id: id * 10, name: `Show ${id}` }, ...extra,
});
const webEpisode = (id, airstamp) => {
    const { show, ...ep } = tvEpisode(id, airstamp);
    return { ...ep, _embedded: { show } };
};

/** Answers like TVMaze: no country means US, no date means today in New York. */
function tvMaze({ tv = {}, web = {}, failing = () => false }) {
    const calls = [];
    const fetch = async (address) => {
        const url = new URL(address);
        calls.push(url);
        if (failing(url, calls)) {
            return { ok: false, status: 429, json: async () => ({ name: "Too Many Requests" }) };
        }
        const date = url.searchParams.get("date") ||
            new Date().toLocaleDateString("en-CA", { timeZone: "America/New_York" });
        const key = `${url.searchParams.get("country") || "US"} ${date}`;
        const body = url.pathname === "/schedule/web" ? web[date] : tv[key];
        return { ok: true, status: 200, json: async () => body || [] };
    };
    return { fetch, calls };
}

/** The log lines that make Google send the email. */
const alerts = () => console.error.mock.calls
    .map(({ arguments: [line] }) => line)
    .filter((line) => line.startsWith("{"))
    .map((line) => JSON.parse(line));

async function run(source, { scheduleTime = SCHEDULED, send } = {}) {
    const messages = [];
    const { fetch } = tvMaze(source);
    const sent = await notifyNewEpisodes({
        scheduleTime,
        fetch,
        send: send || (async (message) => { messages.push(message); }),
        wait: () => new Promise((resolve) => setImmediate(resolve)),
    });
    return { sent, messages, topics: messages.map((m) => m.topic) };
}

test("sends a push for TV and streaming episodes", async () => {
    const { sent, topics } = await run({
        tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")] },
        web: { "2026-12-24": [webEpisode(2, "2026-12-24T19:45:00+00:00")] },
    });
    assert.equal(sent, 2);
    assert.deepEqual(topics, ["show_10", "show_20"]);
});

test("an episode on the hour is sent once across two runs", async () => {
    const source = { tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T20:00:00+00:00")] } };
    const first = await run(source);
    mock.timers.setTime(new Date("2026-12-24T21:00:00Z").getTime());
    const second = await run(source, { scheduleTime: "2026-12-24T21:00:00Z" });
    assert.equal(first.sent + second.sent, 1);
    assert.equal(first.sent, 1);
});

test("a run that starts late still covers its whole hour", async () => {
    mock.timers.setTime(new Date("2026-12-24T20:04:00Z").getTime());
    const { topics } = await run({
        tv: { "US 2026-12-24": [
            tvEpisode(1, "2026-12-24T19:02:00+00:00"),
            tvEpisode(2, "2026-12-24T20:03:00+00:00"),
        ] },
    });
    assert.deepEqual(topics, ["show_10"]);
});

test("a late US show is found after the date changes in New York", async () => {
    mock.timers.setTime(new Date("2026-12-25T05:00:00Z").getTime());
    const { topics } = await run(
        { tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-25T04:30:00+00:00")] } },
        { scheduleTime: "2026-12-25T05:00:00Z" },
    );
    assert.deepEqual(topics, ["show_10"]);
});

test("TV shows from other countries are sent", async () => {
    const { topics } = await run({
        tv: { "GB 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")] },
    });
    assert.deepEqual(topics, ["show_10"]);
});

test("an episode listed in two schedules is sent once", async () => {
    const { sent } = await run({
        tv: {
            "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")],
            "CA 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")],
        },
        web: { "2026-12-24": [webEpisode(1, "2026-12-24T19:30:00+00:00")] },
    });
    assert.equal(sent, 1);
});

test("the text has no server time and names a special as one", async () => {
    const { messages } = await run({
        tv: { "US 2026-12-24": [
            tvEpisode(1, "2026-12-24T19:30:00+00:00"),
            tvEpisode(2, "2026-12-24T19:30:00+00:00", { number: null, name: "Christmas" }),
        ] },
    });
    assert.deepEqual(messages.map((m) => m.data.body), ["S1 E2 - Pilot", "S1 Special - Christmas"]);
});

test("a push carries the airing time only if TVMaze knows it", async () => {
    const { messages } = await run({
        tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00", { airtime: "14:30" })] },
        web: { "2026-12-24": [{ ...webEpisode(2, "2026-12-24T20:00:00+00:00"), airtime: "" }] },
    });
    assert.equal(messages[0].data.airTime, "2026-12-24T19:30:00+00:00");
    assert.equal("airTime" in messages[1].data, false);
});

test("a rate limited request is tried again", async () => {
    let refused = 0;
    const { sent } = await run({
        tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")] },
        failing: (url) => url.pathname === "/schedule" && refused++ < 1,
    });
    assert.equal(sent, 1);
});

const onlyStreamingWorks = {
    web: { "2026-12-24": [webEpisode(2, "2026-12-24T19:45:00+00:00")] },
    failing: (url) => url.pathname === "/schedule",
};

test("a run with a missing schedule fails before it sends anything", async () => {
    const send = mock.fn(async () => {});
    await assert.rejects(run(onlyStreamingWorks, { send }), /TVMaze/);
    assert.equal(send.mock.callCount(), 0);
});

test("a repeat of the run announces every episode once", async () => {
    const delivered = [];
    const send = async ({ topic }) => { delivered.push(topic); };
    const source = {
        ...onlyStreamingWorks,
        tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")] },
    };
    await assert.rejects(run(source, { send }));
    mock.timers.setTime(new Date("2026-12-24T20:03:00Z").getTime());
    await run({ ...source, failing: () => false }, { send });
    assert.deepEqual(delivered, ["show_10", "show_20"]);
});

test("one schedule that stays down does not hold up the others for long", async () => {
    mock.timers.setTime(new Date("2026-12-24T20:07:00Z").getTime());
    const { topics } = await run(onlyStreamingWorks);
    assert.deepEqual(topics, ["show_20"]);
});

test("the run fails for as long as every schedule is down", async () => {
    await assert.rejects(run({ failing: () => true }), /TVMaze/);
    mock.timers.setTime(new Date("2026-12-24T20:50:00Z").getTime());
    await assert.rejects(run({ failing: () => true }), /TVMaze/);
});

test("one failed send does not stop the rest", async () => {
    const delivered = [];
    const { sent } = await run(
        { tv: { "US 2026-12-24": [1, 2].map((id) => tvEpisode(id, "2026-12-24T19:30:00+00:00")) } },
        { send: async ({ topic }) => {
            if (topic === "show_10") throw new Error("bad topic");
            delivered.push(topic);
        } },
    );
    assert.equal(sent, 1);
    assert.deepEqual(delivered, ["show_20"]);
});

test("a send that hangs neither stops the rest nor fails the run", { timeout: 2_000 }, async () => {
    const delivered = [];
    const { sent } = await run(
        { tv: { "US 2026-12-24": [1, 2].map((id) => tvEpisode(id, "2026-12-24T19:30:00+00:00")) } },
        { send: async ({ topic }) => {
            if (topic === "show_10") await new Promise(() => {});
            delivered.push(topic);
        } },
    );
    assert.equal(sent, 1);
    assert.deepEqual(delivered, ["show_20"]);
});

test("a push that could not be sent raises the alert", async () => {
    await run(
        { tv: { "US 2026-12-24": [1, 2].map((id) => tvEpisode(id, "2026-12-24T19:30:00+00:00")) } },
        { send: async ({ topic }) => { if (topic === "show_10") throw new Error("bad topic"); } },
    );
    assert.deepEqual(alerts(), [{
        severity: "ERROR",
        alert: "notifications-lost",
        message: "Notifications lost: 1 of 2 could not be sent",
    }]);
});

test("going ahead without a schedule raises the alert", async () => {
    mock.timers.setTime(new Date("2026-12-24T20:07:00Z").getTime());
    await run(onlyStreamingWorks);
    assert.equal(alerts().length, 1);
    assert.match(alerts()[0].message, /TVMaze schedules failed/);
});

test("an outage raises the alert only when the last repeat fails too", async () => {
    for (const [minute, expected] of [["00", 0], ["15", 0], ["38", 0], ["46", 1]]) {
        mock.timers.setTime(new Date(`2026-12-24T20:${minute}:00Z`).getTime());
        await assert.rejects(run({ failing: () => true }), /TVMaze/);
        assert.equal(alerts().length, expected, `at 20:${minute}`);
    }
});

test("no alert for a good run or for one that is repeated", async () => {
    await run({ tv: { "US 2026-12-24": [tvEpisode(1, "2026-12-24T19:30:00+00:00")] } });
    await assert.rejects(run(onlyStreamingWorks));
    assert.deepEqual(alerts(), []);
});
