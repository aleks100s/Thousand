const { initializeApp } = require("firebase-admin/app");
const { getDatabase } = require("firebase-admin/database");
const { logger } = require("firebase-functions");
const { onSchedule } = require("firebase-functions/v2/scheduler");

initializeApp();

const DAY = 24 * 60 * 60 * 1000;
const LOBBY_RETENTION = DAY;
const FINISHED_GAME_RETENTION = 7 * DAY;
const UNFINISHED_GAME_RETENTION = 30 * DAY;
const PAGE_SIZE = 100;
const CONCURRENT_DELETIONS = 10;

exports.cleanupMultiplayer = onSchedule(
    {
        schedule: "0 3 * * *",
        timeZone: "Asia/Krasnoyarsk",
        region: "europe-west1",
        maxInstances: 1,
        concurrency: 1,
        timeoutSeconds: 540,
    },
    async () => {
        const now = Date.now();
        const database = getDatabase();
        const deletedLobbies = await deleteExpired(
            database.ref("lobbies"),
            "lastActivityAt",
            now - LOBBY_RETENTION,
            () => now - LOBBY_RETENTION,
        );
        const deletedGames = await deleteExpired(
            database.ref("games"),
            "lastGameplayAt",
            now - FINISHED_GAME_RETENTION,
            (game) => {
                const players = Object.values(game.players ?? {});
                const finished = players.some((player) => player?.isWinner === true);
                return now - (finished ? FINISHED_GAME_RETENTION : UNFINISHED_GAME_RETENTION);
            },
        );

        logger.info("Multiplayer cleanup completed", { deletedLobbies, deletedGames });
    },
);

async function deleteExpired(collection, timestampField, latestCutoff, cutoffFor) {
    const ordered = collection.orderByChild(timestampField).endAt(latestCutoff);
    const isExpired = (record) => {
        const timestamp = record?.[timestampField];
        return Number.isSafeInteger(timestamp) && timestamp > 0 && timestamp <= cutoffFor(record);
    };

    let query = ordered.startAt(1).limitToFirst(PAGE_SIZE);
    let deleted = 0;
    while (true) {
        const page = await query.get();
        const candidates = [];
        let last;
        page.forEach((entry) => {
            last = entry;
            if (isExpired(entry.val())) candidates.push(entry.ref);
        });

        for (let offset = 0; offset < candidates.length; offset += CONCURRENT_DELETIONS) {
            const batch = candidates.slice(offset, offset + CONCURRENT_DELETIONS);
            const results = await Promise.all(batch.map(async (reference) => {
                let expired = false;
                const result = await reference.transaction((record) => {
                    expired = isExpired(record);
                    // RTDB may initially pass null before retrying with the server value.
                    if (record === null || expired) return null;
                    return undefined;
                }, undefined, false);
                return result.committed && expired;
            }));
            deleted += results.filter(Boolean).length;
        }

        if (page.numChildren() < PAGE_SIZE) return deleted;
        query = ordered.startAfter(last.child(timestampField).val(), last.key).limitToFirst(PAGE_SIZE);
    }
}
