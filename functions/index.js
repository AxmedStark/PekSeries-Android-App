const { onSchedule } = require("firebase-functions/v2/scheduler");
const admin = require("firebase-admin");
const { notifyNewEpisodes } = require("./episodes");

admin.initializeApp();

// On the hour, because notifyNewEpisodes covers whole clock hours. The timeout
// leaves room for its retries.
exports.checkNewEpisodes = onSchedule({ schedule: "0 * * * *", timeoutSeconds: 120 }, (event) =>
    notifyNewEpisodes({
        scheduleTime: event.scheduleTime,
        send: (message) => admin.messaging().send(message),
    }));
