const { randomInt, randomUUID } = require("node:crypto");
const { initializeApp } = require("firebase-admin/app");
const { getDatabase } = require("firebase-admin/database");
const { logger } = require("firebase-functions");
const { HttpsError, onCall } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");

initializeApp();

const REGION = "europe-west1";
const DAY = 24 * 60 * 60 * 1000;
const LOBBY_RETENTION = DAY;
const GAME_RETENTION = 7 * DAY;
const RESERVATION_GRACE_PERIOD = 60 * 60 * 1000;
const PAGE_SIZE = 100;
const CONCURRENT_DELETIONS = 10;
const MAX_PLAYERS = 16;
const GOAL = 1000;
const START_LIMIT = 50;

const callable = (handler) => onCall({ region: REGION }, async (request) => {
    if (!request.auth?.uid) throw new HttpsError("unauthenticated", "Войдите в аккаунт, чтобы играть.");
    try {
        return await handler(request.auth.uid, request.data ?? {});
    } catch (error) {
        if (error instanceof HttpsError) throw error;
        logger.error("Multiplayer command failed", error);
        throw new HttpsError("internal", "The multiplayer action could not be completed.");
    }
});

exports.createLobby = callable(async (uid, data) => {
    const requestId = requireString(data.requestId, "requestId", 36, 36);
    if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(requestId)) throw new HttpsError("invalid-argument", "Invalid requestId.");
    const player = validatePlayer(data.player, uid);
    const settings = validateSettings(data.settings);
    const db = getDatabase();
    const proposedKey = db.ref("multiplayerGames").push().key;
    if (!proposedKey) throw new HttpsError("internal", "Could not allocate a lobby.");
    const requestRef = db.ref(`multiplayerRequests/${uid}/${requestId}`);
    const now = Date.now();
    const reservation = await requestRef.transaction((value) => ({
        key: reservationKey(value) ?? proposedKey,
        reservedAt: now,
    }), undefined, false);
    const key = reservationKey(reservation.snapshot.val());
    if (!key) throw new HttpsError("internal", "Could not reserve this request.");
    const ref = db.ref(`multiplayerGames/${key}`);
    const existing = await ref.get();
    if (existing.exists()) return { key, code: existing.child("lobbyCode").val() };

    for (let attempt = 0; attempt < 12; attempt += 1) {
        const code = randomLobbyCode();
        const codeRef = db.ref(`multiplayerLobbyCodes/${code}`);
        const codeReservation = await codeRef.transaction((value) => (
            value === null ? { key, reservedAt: now } : undefined
        ), undefined, false);
        if (!codeReservation.committed) continue;

        const game = {
            status: "WAITING", host: uid, lobbyCode: code, settings, creatorRequestId: requestId,
            players: { 0: player }, playerCount: 1, memberIds: { [uid]: "0" }, onlinePlayerIds: { [uid]: true },
            createdAt: now, lastActivityAt: now,
        };
        // A failed call can have committed. Recovery keeps the reservation until it can verify the game.
        const create = await ref.transaction((current) => current === null ? game : undefined, undefined, false);
        if (create.committed) return { key, code };
        await releaseReservation(codeRef, key);
        const current = create.snapshot.val();
        if (current) return { key, code: current.lobbyCode };
    }
    throw new HttpsError("resource-exhausted", "Could not reserve a lobby code. Try again.");
});

exports.joinLobby = callable(async (uid, data) => {
    const code = requireString(data.code, "code", 5, 5);
    if (!/^[A-Z0-9]{5}$/.test(code)) throw new HttpsError("invalid-argument", "Invalid lobby code.");
    const player = validatePlayer(data.player, uid);
    const db = getDatabase();
    const key = reservationKey((await db.ref(`multiplayerLobbyCodes/${code}`).get()).val());
    if (typeof key !== "string") throw new HttpsError("not-found", "Lobby not found.");
    const ref = db.ref(`multiplayerGames/${key}`);
    let error;
    const result = await ref.transaction((game) => {
        error = null;
        if (game === null) return null;
        if (game.lobbyCode !== code) { error = "not-found"; return; }
        if (game.memberIds?.[uid]) return game;
        if (game.status !== "WAITING") { error = "not-found"; return; }
        const slots = Object.keys(game.players ?? {}).map(Number).filter(Number.isInteger);
        if (slots.length >= MAX_PLAYERS) { error = "resource-exhausted"; return; }
        const slot = String(slots.length ? Math.max(...slots) + 1 : 0);
        const normalized = { ...player, id: Number(slot), diceSkin: validSkin(player.diceSkin) ? player.diceSkin : "standard" };
        game.players ??= {};
        game.memberIds ??= {};
        game.onlinePlayerIds ??= {};
        game.players[slot] = normalized;
        game.memberIds[uid] = slot;
        game.onlinePlayerIds[uid] = true;
        game.playerCount = slots.length + 1;
        game.lastActivityAt = Date.now();
        return game;
    }, undefined, false);
    if (error) throw new HttpsError(error, error === "not-found" ? "Лобби не найдено или игра уже началась." : "В лобби нет свободных мест.");
    if (!result.committed || !result.snapshot.exists()) throw new HttpsError("not-found", "Лобби не найдено.");
    return { key };
});

exports.leaveLobby = callable(async (uid, { key }) => {
    const ref = gameRef(key);
    let deletedGame;
    const result = await ref.transaction((game) => {
        deletedGame = undefined;
        if (game === null) return null;
        if (!game || game.status !== "WAITING" || !memberSlot(game, uid)) return;
        if (game.host === uid) {
            deletedGame = game;
            return null;
        }
        removeMember(game, uid);
        game.playerCount = Object.keys(game.players ?? {}).length;
        game.lastActivityAt = Date.now();
        return game;
    }, undefined, false);
    if (!result.committed || (!deletedGame && !result.snapshot.exists())) {
        throw new HttpsError("failed-precondition", "Вы не состоите в этом лобби ожидания.");
    }
    if (deletedGame) await releaseGameReservations(deletedGame, key);
    return { deleted: deletedGame !== undefined };
});

exports.startGame = callable(async (uid, { key }) => {
    const ref = gameRef(key);
    let failure;
    const result = await ref.transaction((game) => {
        failure = null;
        if (game === null) return null;
        if (game?.status === "IN_PROGRESS" && game.host === uid) return game;
        if (!game || game.status !== "WAITING") { failure = "failed-precondition"; return; }
        if (game.host !== uid) { failure = "permission-denied"; return; }
        const members = Object.entries(game.players ?? {}).filter(([, p]) => p?.user?.id && game.memberIds?.[p.user.id]);
        if (members.length < 2) { failure = "failed-precondition"; return; }
        shuffle(members);
        const players = {};
        const memberIds = {};
        const progress = {};
        members.forEach(([, player], index) => {
            const id = player.user.id;
            players[index] = { ...player, id: index };
            memberIds[id] = String(index);
            progress[index] = freshProgress();
        });
        const roundId = randomUUID();
        const now = Date.now();
        game.status = "IN_PROGRESS";
        game.players = players;
        game.playerCount = members.length;
        game.memberIds = memberIds;
        delete game.onlinePlayerIds;
        game.rounds = { [roundId]: freshRound(roundId, progress, false, now) };
        game.roundId = roundId;
        game.lastGameplayAt = now;
        delete game.lastActivityAt;
        delete game.finishedAt;
        return game;
    }, undefined, false);
    if (failure) throw new HttpsError(failure, failure === "permission-denied" ? "Только создатель лобби может начать игру." : "Нужно не менее двух игроков, чтобы начать игру.");
    if (!result.committed || !result.snapshot.exists()) throw new HttpsError("failed-precondition", "Не удалось начать игру. Обновите список игроков и попробуйте снова.");
    return { key };
});

exports.leaveGame = presenceCommand(false);
exports.returnToGame = presenceCommand(true);

exports.finishGame = callable(async (uid, data) => {
    const key = data.key;
    const roundId = requireString(data.roundId, "roundId", 1, 80);
    const turnNumber = requireInteger(data.turnNumber, "turnNumber", 1, 1000000);
    const messages = validateMessages(data.messagesToShow);
    const ref = gameRef(key);
    let failure;
    let newlyFinished = false;
    const now = Date.now();
    const result = await ref.transaction((game) => {
        failure = null;
        newlyFinished = false;
        if (game === null) return null;
        if (!game || !isMember(game, uid)) { failure = "permission-denied"; return; }
        if (game.status === "FINISHED") {
            if (game.roundId === roundId && game.lastFinishedTurnNumber === turnNumber) return game;
            failure = "failed-precondition"; return;
        }
        if (game.status !== "IN_PROGRESS" || game.roundId !== roundId) { failure = "failed-precondition"; return; }
        const round = game.rounds?.[roundId];
        const currentIndex = round?.currentPlayerIndex;
        const player = game.players?.[currentIndex];
        const slot = memberSlot(game, uid);
        if (!round || !player || slot !== String(currentIndex)) { failure = "permission-denied"; return; }
        const achievement = round.achievementTurn ?? {};
        if (turnNumber !== (achievement.number ?? 0) + 1) { failure = "failed-precondition"; return; }
        const rolls = arrayFromFirebase(round.currentTurn);
        if (!rolls.length) { failure = "failed-precondition"; return; }
        let expectedDiceCount = 5;
        let total = 0;
        for (const roll of rolls) {
            const score = scoreDice(roll?.dice);
            if (!roll || roll.dice.length !== expectedDiceCount || score !== roll.result) { failure = "invalid-argument"; return; }
            const remainingDice = roll.dice.length - scoreDiceCount(roll.dice);
            expectedDiceCount = remainingDice === 0 ? 5 : remainingDice;
            if (score === 0 && roll !== rolls.at(-1)) { failure = "invalid-argument"; return; }
            total += score;
        }
        if (rolls.at(-1).result === 0) total = 0;
        const progress = cloneProgress(round.progress, game.players);
        const currentProgress = progress[String(currentIndex)];
        if (game.settings.hasStartLimit && !currentProgress.hasPassedStartLimit && total < START_LIMIT) { failure = "failed-precondition"; return; }
        if (currentProgress.currentScore + total < GOAL) { failure = "failed-precondition"; return; }
        currentProgress.currentScore += total;
        currentProgress.boltCount = 0;
        currentProgress.isWinner = true;
        const finishedRound = {
            ...round,
            progress,
            currentPlayerIndex: -1,
            currentTurn: [], currentRoll: null, rollAbility: "UNAVAILABLE", buttons: [],
            messagesToShow: messages,
            achievementTurn: {
                ...achievement, roundId, number: turnNumber, nextPlayerIndex: -1,
                total, playerId: player.user.id,
            },
        };
        game.rounds = { [roundId]: finishedRound };
        game.status = "FINISHED";
        game.finishedAt = now;
        game.lastGameplayAt = now;
        game.lastFinishedTurnNumber = turnNumber;
        game.reaction = null;
        newlyFinished = true;
        return game;
    }, undefined, false);
    if (failure) throw new HttpsError(failure, "Ход устарел или не может завершить игру. Обновите игру и попробуйте снова.");
    if (!result.committed || !result.snapshot.exists()) throw new HttpsError("failed-precondition", "Не удалось завершить игру. Обновите игру и попробуйте снова.");
    return { newlyFinished, game: result.snapshot.val() };
});

exports.deleteGame = callable(async (uid, { key }) => {
    const ref = gameRef(key);
    let deletedGame;
    const result = await ref.transaction((game) => {
        deletedGame = undefined;
        if (game === null) return null;
        if (!game || !isMember(game, uid) || !["IN_PROGRESS", "FINISHED"].includes(game.status)) return;
        deletedGame = game;
        return null;
    }, undefined, false);
    if (!result.committed || !deletedGame) throw new HttpsError("permission-denied", "Удалить игру может только её участник.");
    await releaseGameReservations(deletedGame, key);
    return { deleted: true };
});

exports.rematch = callable(async (uid, data) => {
    const roundId = requireString(data.roundId, "roundId", 1, 80);
    const ref = gameRef(data.key);
    let failure;
    const result = await ref.transaction((game) => {
        failure = null;
        if (game === null) return null;
        if (!game || !isMember(game, uid)) { failure = "permission-denied"; return; }
        if (game.status === "IN_PROGRESS" && game.rematchFromRoundId === roundId) return game;
        if (game.status !== "FINISHED" || game.roundId !== roundId) { failure = "failed-precondition"; return; }
        const members = Object.entries(game.players ?? {});
        if (members.length < 2) { failure = "failed-precondition"; return; }
        const newRoundId = randomUUID();
        const progress = {};
        const players = {};
        members.forEach(([slot, player]) => {
            progress[slot] = freshProgress();
            players[slot] = { ...player };
        });
        const now = Date.now();
        game.status = "IN_PROGRESS";
        game.playerCount = members.length;
        game.rematchFromRoundId = roundId;
        game.roundId = newRoundId;
        game.rounds = { [newRoundId]: freshRound(newRoundId, progress, true, now) };
        game.players = players;
        game.finishedAt = null;
        game.lastGameplayAt = now;
        game.reaction = null;
        delete game.lastFinishedTurnNumber;
        return game;
    }, undefined, false);
    if (failure) throw new HttpsError(failure, "Нельзя начать реванш для этой игры сейчас.");
    if (!result.committed || !result.snapshot.exists()) throw new HttpsError("failed-precondition", "Нельзя начать реванш для этой игры сейчас.");
    return { key: data.key };
});

function presenceCommand(online) {
    return callable(async (uid, { key }) => {
        const ref = gameRef(key);
        let failure;
        const result = await ref.transaction((game) => {
            failure = null;
            if (game === null) return null;
            if (!game || !isMember(game, uid) || !["IN_PROGRESS", "FINISHED"].includes(game.status)) { failure = "permission-denied"; return; }
            game.onlinePlayerIds ??= {};
            if (online) game.onlinePlayerIds[uid] = true;
            else delete game.onlinePlayerIds[uid];
            return game;
        }, undefined, false);
        if (failure || !result.committed || !result.snapshot.exists()) throw new HttpsError(failure ?? "failed-precondition", "Не удалось обновить статус присутствия.");
        return { online };
    });
}

exports.cleanupMultiplayer = onSchedule(
    { schedule: "0 3 * * *", timeZone: "Asia/Krasnoyarsk", region: REGION, maxInstances: 1, concurrency: 1, timeoutSeconds: 540 },
    async () => {
        const now = Date.now();
        const database = getDatabase();
        const deletedLobbies = await deleteExpired(database.ref("lobbies"), "lastActivityAt", now - LOBBY_RETENTION);
        const deletedGames = await deleteExpired(database.ref("games"), "lastGameplayAt", now - GAME_RETENTION);
        const games = database.ref("multiplayerGames");
        const deletedWaitingGames = await deleteExpired(
            games, "lastActivityAt", now - LOBBY_RETENTION, releaseGameReservations,
        );
        const deletedMultiplayerGames = await deleteExpired(
            games, "lastGameplayAt", now - GAME_RETENTION, releaseGameReservations,
        );
        const deletedCodes = await scanByKey(database.ref("multiplayerLobbyCodes"), (entry) =>
            cleanReservation(entry, games, now, (game) => game.child("lobbyCode").val() === entry.key),
        );
        const deletedRequests = await scanByKey(database.ref("multiplayerRequests"), (user) =>
            scanByKey(user.ref, (entry) => cleanReservation(entry, games, now, (game) =>
                game.child("host").val() === user.key && game.child("creatorRequestId").val() === entry.key)),
        );
        logger.info("Multiplayer cleanup completed", {
            deletedLobbies, deletedGames, deletedWaitingGames, deletedMultiplayerGames,
            deletedCodes, deletedRequests,
        });
    },
);

async function deleteExpired(collection, timestampField, cutoff, afterDelete = async () => {}) {
    const ordered = collection.orderByChild(timestampField).endAt(cutoff);
    const isExpired = (record) => {
        const timestamp = record?.[timestampField];
        return Number.isSafeInteger(timestamp) && timestamp > 0 && timestamp <= cutoff;
    };
    let query = ordered.startAt(1).limitToFirst(PAGE_SIZE);
    let deleted = 0;
    while (true) {
        const page = await query.get();
        const candidates = [];
        let last;
        page.forEach((entry) => { last = entry; if (isExpired(entry.val())) candidates.push(entry); });
        for (let offset = 0; offset < candidates.length; offset += CONCURRENT_DELETIONS) {
            const batch = candidates.slice(offset, offset + CONCURRENT_DELETIONS);
            const results = await Promise.all(batch.map(async (entry) => {
                let deletedRecord;
                const result = await entry.ref.transaction((record) => {
                    deletedRecord = isExpired(record) ? record : undefined;
                    if (record === null || deletedRecord) return null;
                    return undefined;
                }, undefined, false);
                if (!result.committed || !deletedRecord) return false;
                await afterDelete(deletedRecord, entry.key);
                return true;
            }));
            deleted += results.filter(Boolean).length;
        }
        if (page.numChildren() < PAGE_SIZE) return deleted;
        query = ordered.startAfter(last.child(timestampField).val(), last.key).limitToFirst(PAGE_SIZE);
    }
}

function freshProgress() { return { currentScore: 0, isWinner: false, boltCount: 0, hasPassedStartLimit: false }; }
function freshRound(roundId, progress, isRematch, now) {
    return { currentPlayerIndex: 0, currentTurn: [], currentRoll: null, rollAbility: "REQUIRED", buttons: ["ROLL_THE_DICE"], messagesToShow: [],
        achievementTurn: { roundId, number: 0, nextPlayerIndex: 0, total: 0, hasCompleteNumbering: true, isRematch, startedAt: now }, progress };
}
function cloneProgress(progress, players) {
    return Object.fromEntries(Object.keys(players).map((slot) => {
        const value = progress?.[slot] ?? freshProgress();
        return [slot, { currentScore: Number(value.currentScore) || 0, isWinner: value.isWinner === true, boltCount: Number(value.boltCount) || 0, hasPassedStartLimit: value.hasPassedStartLimit === true }];
    }));
}
function scoreDice(dice) {
    if (!Array.isArray(dice) || dice.length < 1 || dice.length > 5) return NaN;
    const values = dice.map((die) => typeof die?.value === "string" ? ({ ONE: 1, TWO: 2, THREE: 3, FOUR: 4, FIVE: 5, SIX: 6 })[die.value] : Number(die?.value));
    if (values.some((v) => !Number.isInteger(v) || v < 1 || v > 6)) return NaN;
    const counts = Array(7).fill(0); values.forEach((v) => counts[v]++);
    let score = 0;
    for (let value = 1; value <= 6; value++) {
        const count = counts[value];
        score += count === 3 ? (value === 1 ? 10 : value) * 10 : count === 4 ? (value === 1 ? 10 : value) * 20 : count === 5 ? (value === 1 ? 10 : value) * 100 : (value === 1 || value === 5 ? (value === 1 ? 10 : 5) * count : 0);
    }
    return score;
}
function scoreDiceCount(dice) {
    const counts = Array(7).fill(0);
    dice.forEach((die) => { const value = typeof die?.value === "string" ? ({ ONE: 1, TWO: 2, THREE: 3, FOUR: 4, FIVE: 5, SIX: 6 })[die.value] : Number(die?.value); counts[value] += 1; });
    return counts.slice(1).reduce((total, count, value) => total + ((count > 0 && ((value === 0 || value === 4) || count >= 3)) ? count : 0), 0);
}
function validatePlayer(value, uid) {
    if (!value || typeof value !== "object" || value.id !== uid) throw new HttpsError("invalid-argument", "Player identity must match the signed-in user.");
    const name = requireString(value.name, "player.name", 1, 40);
    const kinds = ["MainUser", "Remote"];
    const colors = ["Gold", "Sage", "Blue", "Lavender", "Rose", "Teal", "Terracotta", "Coral", "Apricot", "Lemon", "Lime", "Mint", "Cyan", "Sky", "Periwinkle", "Orchid", "Amber", "Seafoam", "Plum"];
    const avatars = ["Neutral", "Male", "Female", "MaleBearded", "FemaleBraided"];
    if (!name.trim() || !kinds.includes(value.kind) || (value.color && !colors.includes(value.color)) || (value.avatar && !avatars.includes(value.avatar))) throw new HttpsError("invalid-argument", "Player profile is invalid.");
    return { id: 0, user: { id: uid, name, kind: "Remote", color: colors.includes(value.color) ? value.color : "Gold", avatar: avatars.includes(value.avatar) ? value.avatar : "Neutral" }, diceSkin: validSkin(value.diceSkin) ? value.diceSkin : "standard" };
}
function validateSettings(settings) {
    if (!settings || typeof settings !== "object") throw new HttpsError("invalid-argument", "Game settings are required.");
    const keys = ["isNotificationEnabled", "isVirtualDiceEnabled", "isShakeEnabled", "hasStartLimit", "isBarrel1Active", "isBarrel2Active", "isBarrel3Active", "isTripleBoltFineActive", "isOvertakeFineActive"];
    const result = {};
    keys.forEach((key) => { if (typeof settings[key] !== "boolean") throw new HttpsError("invalid-argument", `Invalid game setting: ${key}.`); result[key] = settings[key]; });
    return result;
}
function validateMessages(value) {
    if (!Array.isArray(value) || value.length > 30 || value.some((entry) => typeof entry !== "string" || entry.length > 200)) throw new HttpsError("invalid-argument", "Invalid turn messages.");
    return value;
}
function validSkin(value) { return ["standard", "inverted", "wooden", "red", "starry", "winter", "fire", "iron", "rotten", "shine", "monster", "classic", "mystic", "fluffy", "plush", "bone", "toy", "glass", "love", "flower", "mummy", "luck", "leopard"].includes(value); }
function randomLobbyCode() { const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; return Array.from({ length: 5 }, () => alphabet[randomInt(alphabet.length)]).join(""); }
function requireString(value, name, min, max) { if (typeof value !== "string" || value.length < min || value.length > max) throw new HttpsError("invalid-argument", `Invalid ${name}.`); return value; }
function requireInteger(value, name, min, max) { if (!Number.isSafeInteger(value) || value < min || value > max) throw new HttpsError("invalid-argument", `Invalid ${name}.`); return value; }
function gameRef(key) {
    const id = requireString(key, "key", 20, 20);
    if (!/^[A-Za-z0-9_-]{20}$/.test(id)) throw new HttpsError("invalid-argument", "Invalid game key.");
    return getDatabase().ref(`multiplayerGames/${id}`);
}
function memberSlot(game, uid) { const slot = game.memberIds?.[uid]; return typeof slot === "string" && game.players?.[slot]?.user?.id === uid ? slot : null; }
function isMember(game, uid) { return memberSlot(game, uid) !== null; }
function removeMember(game, uid) { const slot = memberSlot(game, uid); if (slot === null) return; delete game.players[slot]; delete game.memberIds[uid]; delete game.onlinePlayerIds?.[uid]; }
function reservationKey(value) {
    return typeof value === "string" ? value : value?.key;
}

async function releaseReservation(ref, key) {
    await ref.transaction((value) => {
        // The SDK can pass null before loading the value from the server.
        if (value === null || reservationKey(value) === key) return null;
        return undefined;
    }, undefined, false);
}

async function releaseGameReservations(game, key) {
    const database = getDatabase();
    const pending = [];
    if (typeof game.lobbyCode === "string") {
        pending.push(releaseReservation(database.ref(`multiplayerLobbyCodes/${game.lobbyCode}`), key));
    }
    if (typeof game.host === "string" && typeof game.creatorRequestId === "string") {
        pending.push(releaseReservation(database.ref(`multiplayerRequests/${game.host}/${game.creatorRequestId}`), key));
    }
    await Promise.all(pending);
}

async function scanByKey(ref, processEntry) {
    const ordered = ref.orderByKey();
    let query = ordered.limitToFirst(PAGE_SIZE);
    let count = 0;
    while (true) {
        const entries = [];
        (await query.get()).forEach((entry) => { entries.push(entry); });
        for (let offset = 0; offset < entries.length; offset += CONCURRENT_DELETIONS) {
            const batch = entries.slice(offset, offset + CONCURRENT_DELETIONS);
            const counts = await Promise.all(batch.map(processEntry));
            count += counts.reduce((total, value) => total + value, 0);
        }
        if (entries.length < PAGE_SIZE) return count;
        query = ordered.startAfter(entries.at(-1).key).limitToFirst(PAGE_SIZE);
    }
}

async function cleanReservation(entry, games, now, matches) {
    const reservation = entry.val();
    const key = reservationKey(reservation);
    if (!key) return 0;
    const reservedAt = reservation?.reservedAt;
    if (typeof reservedAt === "number" && now - reservedAt < RESERVATION_GRACE_PERIOD) return 0;
    const game = await games.child(key).get();
    if (game.exists() && matches(game)) return 0;

    // Legacy reservations have no timestamp. Give a pending creation time to finish.
    let deleted = false;
    const result = await entry.ref.transaction((current) => {
        deleted = false;
        if (current === null) return null;
        if (reservationKey(current) !== key || current?.reservedAt !== reservedAt) return undefined;
        if (typeof reservedAt !== "number") return { key, reservedAt: now };
        deleted = true;
        return null;
    }, undefined, false);
    return result.committed && deleted ? 1 : 0;
}

function arrayFromFirebase(value) { return Array.isArray(value) ? value : Object.keys(value ?? {}).sort((a, b) => Number(a) - Number(b)).map((key) => value[key]); }
function shuffle(items) { for (let i = items.length - 1; i > 0; i -= 1) { const j = randomInt(i + 1); [items[i], items[j]] = [items[j], items[i]]; } }
