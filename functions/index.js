const { onSchedule } = require("firebase-functions/v2/scheduler");
const { initializeApp } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");
const { notifyNewEpisodes } = require("./episodes");

initializeApp();

// On the hour, because notifyNewEpisodes covers whole clock hours. The timeout
// leaves room for its retries and its sending.
//
// Google repeats a failed run after 2, 4, 8, 16 and 16 minutes, for the same hour.
// The last repeat has to end before the next run, or Google may skip that one.
const options = {
    schedule: "0 * * * *",
    timeoutSeconds: 120,
    retryCount: 5,
    minBackoffSeconds: 120,
    maxDoublings: 3,
    maxBackoffSeconds: 960,
};

exports.checkNewEpisodes = onSchedule(options, (event) =>
    notifyNewEpisodes({
        scheduleTime: event.scheduleTime,
        send: (message) => getMessaging().send(message),
    }));
