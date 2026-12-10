//
//  IOSMultiplayerRepository.swift
//  iosApp
//

import ComposeApp
import FirebaseAuth
import FirebaseDatabase
import FirebaseFunctions
import Foundation

final class IOSMultiplayerRepository: NativeMultiplayerRepository {
    private let functions = Functions.functions(region: "europe-west1")

    @MainActor private var presenceObserver: (key: String, token: UUID, reference: DatabaseReference, handle: UInt)?


    @discardableResult
    private func databaseOperation<T>(_ operation: String, _ perform: () async throws -> T) async throws -> T {
        do {
            return try await perform()
        } catch {
            if !(error is CancellationError) {
                logFirebaseError("Database.\(operation)", error)
            }
            throw error
        }
    }

    private func callable(_ name: String, data: [String: Any]) async throws -> Any? {
        try Task.checkCancellation()
        do {
            let result = try await functions.httpsCallable(name).call(data)
            try Task.checkCancellation()
            return result.data
        } catch {
            if !(error is CancellationError) {
                logFirebaseError("Functions.\(name)", error)
            }
            throw error
        }
    }

    private func callableKey(_ name: String, data: [String: Any]) async throws -> String {
        guard let response = try await callable(name, data: data) as? [String: Any],
              let key = response["key"] as? String else {
            throw repositoryError("\(name) returned no game key.")
        }
        return key
    }

    private func keyedGame(from value: Any?, key: String) -> RemoteGame? {
        guard let response = value as? [String: Any],
              let gameValue = response["game"] else {
            return nil
        }
        return FirebaseGameMapper.shared.game(from: firebaseDictionary(from: gameValue), key: key)
    }

    private func repositoryError(_ message: String) -> NSError {
        NSError(domain: "IOSMultiplayerRepository", code: 1, userInfo: [NSLocalizedDescriptionKey: message])
    }

    private func gameReference(_ key: String) -> DatabaseReference {
        Database.database().reference().child("multiplayerGames").child(key)
    }

    private func registerDisconnectPresence(gameKey: String) async throws {
        guard let userId = Auth.auth().currentUser?.uid else { return }
        let presence = gameReference(gameKey).child("onlinePlayerIds").child(userId)
        try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<Void, Error>) in
            presence.onDisconnectSetValue(false) { error, _ in
                if let error {
                    continuation.resume(throwing: error)
                } else {
                    continuation.resume()
                }
            }
        }
    }

    @MainActor
    private func stopPresenceObserver(key: String) {
        if let observer = presenceObserver, observer.key == key {
            observer.reference.removeObserver(withHandle: observer.handle)
            presenceObserver = nil
        }
    }

    @MainActor
    private func monitorPresence(key: String) {
        if let observer = presenceObserver { stopPresenceObserver(key: observer.key) }
        guard let userId = Auth.auth().currentUser?.uid else { return }
        let presence = gameReference(key).child("onlinePlayerIds").child(userId)
        let connection = Database.database().reference().child(".info/connected")
        let token = UUID()
        let handle = connection.observe(.value, with: { [weak self] snapshot in
            guard snapshot.value as? Bool == true else { return }
            presence.onDisconnectSetValue(false) { error, _ in
                if let error {
                    logFirebaseError("Database.registerPresenceDisconnect", error)
                    return
                }
                Task { @MainActor [weak self] in
                    guard self?.presenceObserver?.token == token else { return }
                    presence.setValue(true)
                }
            }
        })
        presenceObserver = (key, token, connection, handle)
    }

    override func createLobby(gameSettings: GameSettings, player: ComposeApp.User, requestId: String) async throws -> String {
        try await callableKey("createLobby", data: [
            "requestId": requestId,
            "settings": swiftDictionary(from: FirebaseGameSettingsMapper.shared.dictionary(from: gameSettings)),
            "player": swiftDictionary(from: FirebaseUserMapper.shared.dictionary(from: player)),
        ])
    }

    override func joinLobby(id: String, player: ComposeApp.User) async throws -> String {
        try await callableKey("joinLobby", data: [
            "code": id,
            "player": swiftDictionary(from: FirebaseUserMapper.shared.dictionary(from: player)),
        ])
    }

    override func disconnectFromLobby(key: String) async throws {
        _ = try await callable("leaveLobby", data: ["key": key])
    }

    override func startGame(key: String) async throws {
        _ = try await callable("startGame", data: ["key": key])
    }

    override func leaveGame(key: String) async throws {
        await stopPresenceObserver(key: key)
        do {
            _ = try await callable("leaveGame", data: ["key": key])
            if let userId = Auth.auth().currentUser?.uid {
                try await gameReference(key).child("onlinePlayerIds").child(userId).cancelDisconnectOperations()
            }
        } catch {
            if !(error is CancellationError) { await monitorPresence(key: key) }
            throw error
        }
    }

    override func returnToGame(key: String) async throws {
        try await registerDisconnectPresence(gameKey: key)
        _ = try await callable("returnToGame", data: ["key": key])
        await monitorPresence(key: key)
    }

    override func rematch(key: String, roundId: String) async throws {
        _ = try await callable("rematch", data: ["key": key, "roundId": roundId])
    }

    override func observeGame(key: String) -> any Kotlinx_coroutines_coreFlow {
        let bridge = GameFlowBridge()
        guard Auth.auth().currentUser != nil else {
            bridge.closeWithError(message: "Authentication required")
            return bridge.flow(removeObserver: {})
        }

        let reference = gameReference(key)
        let handle = reference.observe(.value, with: { [weak self] snapshot in
            guard snapshot.exists() else {
                bridge.closeMissingGame()
                return
            }
            guard let self,
                  let game = FirebaseGameMapper.shared.game(from: self.firebaseDictionary(from: snapshot.value), key: snapshot.key) else {
                bridge.closeWithError(message: "Failed to fetch game")
                return
            }
            bridge.emit(game: game)
        }, withCancel: { error in
            logFirebaseError("Database.observeGame", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow(removeObserver: { [weak self] in
            reference.removeObserver(withHandle: handle)
            Task { @MainActor in self?.stopPresenceObserver(key: key) }
        })
    }

    override func userGames() -> any Kotlinx_coroutines_coreFlow {
        let bridge = GameListFlowBridge()
        let userId = Auth.auth().currentUser?.uid ?? ""
        let reference = Database.database().reference().child("multiplayerGames")
        let handle = reference.observe(.value, with: { [weak self] snapshot in
            guard let self else { return }
            guard !userId.isEmpty else {
                bridge.emit(games: [])
                return
            }

            let games = snapshot.children.allObjects.compactMap { child -> RemoteGame? in
                guard let child = child as? DataSnapshot,
                      let value = child.value as? [String: Any],
                      let members = value["memberIds"] as? [String: Any],
                      members[userId] != nil else {
                    return nil
                }
                return FirebaseGameMapper.shared.game(from: self.firebaseDictionary(from: value), key: child.key)
            }
            bridge.emit(games: games)
        }, withCancel: { error in
            logFirebaseError("Database.userGames", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow(removeObserver: {
            reference.removeObserver(withHandle: handle)
        })
    }

    override func updateGame(game: RemoteGame) async throws {
        let updates = swiftDictionary(from: FirebaseGameMapper.shared.roundUpdates(from: game))
        try await databaseOperation("updateGame") {
            try await gameReference(game.key).updateChildValues(updates)
        }
    }

    override func updatePlayerDiceSkin(game: RemoteGame, skin: DiceSkin) async throws {
        guard let userId = Auth.auth().currentUser?.uid,
              let path = FirebaseGameMapper.shared.diceSkinPath(game: game, userId: userId) else {
            return
        }
        try await databaseOperation("updatePlayerDiceSkin") {
            try await gameReference(game.key).child(path).setValue(skin.storageId)
        }
    }

    override func sendReaction(gameKey: String, reaction: UserReaction) async throws {
        let value = swiftDictionary(from: FirebaseGameMapper.shared.reactionDictionary(from: reaction))
        try await databaseOperation("sendReaction") {
            try await gameReference(gameKey).child("reaction").setValue(value)
        }
    }

    override func updatePlayerOnlineStatus(gameKey: String, isOnline: Bool) async throws {
        guard let userId = Auth.auth().currentUser?.uid else { return }
        let presence = gameReference(gameKey).child("onlinePlayerIds").child(userId)
        if isOnline {
            await monitorPresence(key: gameKey)
        } else {
            await stopPresenceObserver(key: gameKey)
            try await databaseOperation("updatePlayerOnlineStatus") {
                try await presence.setValue(false)
            }
        }
    }

    override func saveGameResult(game: RemoteGame) async throws -> FinishedGameSaveResult? {
        guard let turn = game.achievementTurn else { throw repositoryError("Missing round information.") }
        guard let response = try await callable("finishGame", data: [
            "key": game.key,
            "roundId": turn.roundId,
            "turnNumber": turn.number,
            "messagesToShow": game.messagesToShow,
        ]) as? [String: Any],
              let newlyFinished = response["newlyFinished"] as? Bool,
              let savedGame = keyedGame(from: response, key: game.key) else {
            throw repositoryError("finishGame returned an invalid result.")
        }
        return FinishedGameSaveResult(game: savedGame, newlyFinished: newlyFinished)
    }

    override func deleteGamePlatform(key: String, onComplete: @escaping (String?) -> Void) {
        Task {
            do {
                _ = try await callable("deleteGame", data: ["key": key])
                onComplete(nil)
            } catch {
                onComplete(error.localizedDescription)
            }
        }
    }
}
