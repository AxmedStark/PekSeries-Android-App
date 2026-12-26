const HOUR_MS = 60 * 60 * 1000;
const API = "https://api.tvmaze.com";
const ATTEMPTS = 3;
const RETRY_DELAY_MS = 5_000;
const REQUEST_TIMEOUT_MS = 10_000;
const SEND_LIMIT_MS = 60_000;

// How long after the hour a run insists on every schedule before it goes ahead
// without the missing ones.
const WAIT_FOR_ALL_MS = 5 * 60 * 1000;

// Only the last repeat of an hour starts later than this, see the options in index.js.
const LAST_REPEAT_MS = 40 * 60 * 1000;

// Google sends an email for a log entry with this label, see setup-push-alert.sh.
const ALERT = "notifications-lost";

// TVMaze lists TV per country and per local date, and assumes the US and today
// when they are left out. The offsets are the country's earliest and latest
// UTC offset in hours, used to work out which local dates an hour can fall on.
const TV_COUNTRIES = [
    { code: "US", offsets: [-10, -4] },
    { code: "CA", offsets: [-8, -2] },
    { code: "GB", offsets: [0, 1] },
    { code: "AU", offsets: [8, 11] },
    { code: "TR", offsets: [3, 3] },
    { code: "RU", offsets: [2, 12] },
    { code: "KR", offsets: [9, 9] },
    { code: "JP", offsets: [9, 9] },
];

// Streaming is one worldwide list, so it can be any date on Earth.
const WEB_OFFSETS = [-12, 14];

/**
 * The hour that ended at or before the scheduled time. Based on the schedule
 * rather than the clock, so runs that start late leave no gap or overlap.
 */
function windowFor(scheduleTime) {
    const end = Math.floor(new Date(scheduleTime).getTime() / HOUR_MS) * HOUR_MS;
    return { start: end - HOUR_MS, end };
}

function localDates({ start, end }, [minOffset, maxOffset]) {
    const dates = [];
    const last = new Date(end + maxOffset * HOUR_MS).toISOString().slice(0, 10);
    const day = new Date(start + minOffset * HOUR_MS);
    while (day.toISOString().slice(0, 10) <= last) {
        dates.push(day.toISOString().slice(0, 10));
        day.setUTCDate(day.getUTCDate() + 1);
    }
    return dates;
}

function scheduleUrls(window) {
    return [
        ...TV_COUNTRIES.flatMap(({ code, offsets }) =>
            localDates(window, offsets).map((date) => `${API}/schedule?country=${code}&date=${date}`)),
        ...localDates(window, WEB_OFFSETS).map((date) => `${API}/schedule/web?date=${date}`),
    ];
}

async function fetchSchedule(url, { fetch, wait }) {
    for (let attempt = 1; ; attempt++) {
        try {
            const response = await fetch(url, { signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS) });
            if (!response.ok) throw new Error(`HTTP ${response.status}`);
            return await response.json();
        } catch (error) {
            if (attempt === ATTEMPTS) throw new Error(`${url}: ${error.message}`);
            await wait(attempt * RETRY_DELAY_MS);
        }
    }
}

// Google reads the severity and the label only from a line of JSON.
function reportLost(reason) {
    console.error(JSON.stringify({ severity: "ERROR", alert: ALERT, message: `Notifications lost: ${reason}` }));
}

/**
 * Every episode of the window, once each. Throws if a schedule is missing, so
 * that Google repeats the run. Nothing has been sent at that point, so a repeat
 * announces nothing twice. Later in the hour it settles for what did load.
 */
async function loadEpisodes(window, deps) {
    const urls = scheduleUrls(window);
    const results = await Promise.allSettled(urls.map((url) => fetchSchedule(url, deps)));
    const failed = results.filter((result) => result.status === "rejected");
    failed.forEach(({ reason }) => console.error("TVMaze schedule failed:", reason.message));
    if (failed.length > 0) {
        const problem = `${failed.length} of ${urls.length} TVMaze schedules failed`;
        const sinceHour = Date.now() - window.end;
        const repeat = failed.length === urls.length || sinceHour < WAIT_FOR_ALL_MS;
        if (!repeat || sinceHour > LAST_REPEAT_MS) reportLost(problem);
        if (repeat) throw new Error(problem);
    }

    const byId = new Map();
    for (const ep of results.flatMap((result) => result.value || [])) {
        const airTime = Date.parse(ep.airstamp);
        // The end is included and the start is not: an episode at 20:00 goes
        // out with the 20:00 run, and only with that one.
        if (airTime > window.start && airTime <= window.end) byId.set(ep.id, ep);
    }
    return [...byId.values()];
}

// /schedule puts the show on `show`, /schedule/web nests it under `_embedded`.
const showOf = (ep) => ep.show || (ep._embedded && ep._embedded.show);

// The airing time is not in the text, because one message goes to every time zone.
// The app adds it. About half of the streaming episodes have no airtime, and then
// airstamp is noon on that day, which is not real, so it is left out.
function messageFor(ep, show) {
    const number = ep.number == null ? "Special" : `E${ep.number}`;
    return {
        topic: `show_${show.id}`,
        data: {
            title: `New episode: ${show.name}`,
            body: `S${ep.season} ${number} - ${ep.name}`,
            showId: String(show.id),
            ...(ep.airtime && { airTime: ep.airstamp }),
        },
        // Data-only messages are normal priority by default, which Doze defers,
        // sometimes for hours. The app builds the notification itself, so
        // delivery must be prompt.
        android: { priority: "high" },
    };
}

// unref, so that a time limit that is no longer needed does not keep Node running.
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms).unref());

/**
 * Sends all messages at once. It never throws and gives up on slow ones, because
 * a run that fails here is repeated and would send the others a second time.
 */
async function sendAll(messages, { send, wait }) {
    let sent = 0;
    const sending = messages.map(async (message) => {
        try {
            await send(message);
            sent++;
        } catch (error) {
            console.error(`Failed to notify ${message.topic}:`, error.message);
        }
    });
    await Promise.race([Promise.all(sending), wait(SEND_LIMIT_MS)]);
    return sent;
}

/** Notifies each show's topic about the episodes of the last hour. */
async function notifyNewEpisodes({ scheduleTime, send, fetch = globalThis.fetch, wait = sleep }) {
    const episodes = await loadEpisodes(windowFor(scheduleTime), { fetch, wait });
    const messages = [];

    for (const ep of episodes) {
        const show = showOf(ep);
        if (!show || show.id === undefined) {
            console.warn("Skipping episode with no resolvable show:", ep.id);
            continue;
        }
        messages.push(messageFor(ep, show));
    }

    const sent = await sendAll(messages, { send, wait });
    console.log(`Check complete. Notifications sent: ${sent} of ${messages.length}`);
    if (sent < messages.length) {
        reportLost(`${messages.length - sent} of ${messages.length} could not be sent`);
    }
    return sent;
}

module.exports = { notifyNewEpisodes, ALERT, LAST_REPEAT_MS };
