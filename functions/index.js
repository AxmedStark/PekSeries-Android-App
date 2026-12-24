const { onSchedule } = require("firebase-functions/v2/scheduler");
const { initializeApp } = require("firebase-admin/app");
const { getMessaging } = require("firebase-admin/messaging");
const { notifyNewEpisodes } = require("./episodes");

initializeApp();

// On the hour, because notifyNewEpisodes covers whole clock hours. The timeout
// leaves room for its retries.
exports.checkNewEpisodes = onSchedule({ schedule: "0 * * * *", timeoutSeconds: 120 }, (event) =>
    notifyNewEpisodes({
        scheduleTime: event.scheduleTime,
        send: (message) => getMessaging().send(message),
    }));
