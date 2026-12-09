//
//  IOSMultiplayerRepository.swift
//  iosApp
//
//  Created by Codex on 23.05.2026.
//

import ComposeApp
import FirebaseAuth
import FirebaseDatabase
import Foundation

final class IOSMultiplayerRepository: NativeMultiplayerRepository {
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

    override func createLobby(gameSettings: GameSettings, player: ComposeApp.User) async throws -> String {
        let gameID = LobbyCode.shared.generate()
        let currentUser = Auth.auth().currentUser
        let host = currentUser?.uid ?? ""
        let key = UUID().uuidString
        let lobby = Lobby(
            id: gameID,
            key: key,
            settings: gameSettings,
            players: [player],
            host: host,
            game: "",
            createdAt: nil
        )

        try await databaseOperation("createLobby") {
            try await Database.database().reference()
                .child(FirebasePath.lobbies)
                .child(key)
                .setValue(swiftDictionary(from: FirebaseLobbyMapper.shared.creationDictionary(from: lobby)))
        }
        return key
    }

    override func joinLobby(id: String, player: ComposeApp.User) async throws -> String {
        guard let currentUser = Auth.auth().currentUser else {
            return ""
        }

        let lobbies = Database.database().reference()
            .child(FirebasePath.lobbies)
        let query = lobbies
            .queryOrdered(byChild: FirebaseLobbyKey.id)
            .queryEqual(toValue: id)
        
        let lobby: (key: String, update: Lobby?) = try await withCheckedThrowingContinuation { continuation in
            query.observeSingleEvent(of: .value, with: { [weak self] snapshot in
                guard let self,
                      let childSnapshot = snapshot.children.allObjects.first as? DataSnapshot,
                      let lobby = self.lobby(from: childSnapshot.firebaseDictionary, key: childSnapshot.key) else {
                    let error = NSError(
                        domain: "IOSMultiplayerRepository",
                        code: 1,
                        userInfo: [NSLocalizedDescriptionKey: "Лобби не найдено"]
                    )
                    logFirebaseError("Database.joinLobby", error)
                    continuation.resume(throwing: error)
                    return
                }

                let key = childSnapshot.key
                
                if lobby.players.contains(where: { $0.id == currentUser.uid }) {
                    continuation.resume(returning: (key, nil))
                    return
                }

                lobby.players.append(player)
                
                continuation.resume(returning: (key, lobby))
            }, withCancel: { error in
                logFirebaseError("Database.joinLobby.find", error)
                continuation.resume(throwing: error)
            })
        }
        
        if let update = lobby.update {
            try Task.checkCancellation()
            try await databaseOperation("joinLobby.write") {
                try await lobbies.child(lobby.key).setValue(dictionary(from: update))
            }
        }
        return lobby.key
    }

    override func connectToLobby(key: String) -> any Kotlinx_coroutines_coreFlow {
        let bridge = GameSettingsFlowBridge()
        let reference = Database.database().reference().child(FirebasePath.lobbies).child(key)

        let handle = reference.observe(.value, with: { [weak self] snapshot in
            guard snapshot.exists() else {
                bridge.closeMissingLobby()
                return
            }
            guard let self, let lobby = self.lobby(from: snapshot.firebaseDictionary, key: snapshot.key) else {
                NSLog("[ThousandFirebase] Database.connectToLobby failed: invalid lobby data")
                bridge.closeWithError(message: "Failed to connect")
                return
            }

            bridge.emit(lobby: lobby)
        }, withCancel: { error in
            logFirebaseError("Database.connectToLobby", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow(removeObserver: {
            reference.removeObserver(withHandle: handle)
        })
    }

    override func disconnectFromLobby(key: String) async throws {
        guard let userId = Auth.auth().currentUser?.uid else {
            return
        }

        let reference = Database.database().reference()
            .child(FirebasePath.lobbies)
            .child(key)
        try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<Void, Error>) in
            reference.runTransactionBlock({ data in
                guard let code = data.childData(byAppendingPath: FirebaseLobbyKey.id).value as? String,
                      !code.isEmpty,
                      let hostId = data.childData(byAppendingPath: "host").value as? String,
                      !hostId.isEmpty else {
                    // The first snapshot may be empty until Firebase checks it against the server.
                    return TransactionResult.success(withValue: data)
                }

                if hostId == userId {
                    data.value = nil
                    return TransactionResult.success(withValue: data)
                }

                let entries = data.childData(byAppendingPath: "players").children.allObjects
                    .compactMap { $0 as? MutableData }
                    .filter { $0.childData(byAppendingPath: "id").value as? String == userId }
                if !entries.isEmpty {
                    for entry in entries {
                        entry.value = nil
                    }
                    data.childData(byAppendingPath: "lastActivityAt").value = ServerValue.timestamp()
                }
                return TransactionResult.success(withValue: data)
            }, andCompletionBlock: { error, _, _ in
                if let error {
                    logFirebaseError("Database.disconnectFromLobby", error)
                    continuation.resume(throwing: error)
                } else {
                    continuation.resume()
                }
            }, withLocalEvents: false)
        }
    }
    
    override func userLobbies() -> any Kotlinx_coroutines_coreFlow {
        let bridge = LobbyListFlowBridge()
        let currentUserId = Auth.auth().currentUser?.uid ?? ""
        let reference = Database.database().reference().child(FirebasePath.lobbies)

        reference.observe(.value, with: { [weak self] snapshot in
            guard let self else {
                return
            }
            guard !currentUserId.isEmpty else {
                bridge.emit(lobbies: [])
                return
            }

            let lobbies = snapshot.children.allObjects.compactMap { child -> Lobby? in
                guard let childSnapshot = child as? DataSnapshot,
                      let lobby = self.lobby(from: childSnapshot.firebaseDictionary, key: childSnapshot.key),
                      lobby.players.contains(where: { $0.id == currentUserId }) else {
                    return nil
                }

                return lobby
            }

            bridge.emit(lobbies: lobbies)
        }, withCancel: { error in
            logFirebaseError("Database.userLobbies", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow
    }
    
    override func startGame(key: String) async throws {
        let lobbyReference = Database.database().reference()
            .child(FirebasePath.lobbies)
            .child(key)

        let snapshot = try await databaseOperation("startGame.readLobby") {
            try await withCheckedThrowingContinuation { (continuation: CheckedContinuation<DataSnapshot, Error>) in
                lobbyReference.observeSingleEvent(of: .value, with: { snapshot in
                    continuation.resume(returning: snapshot)
                }, withCancel: { error in
                    continuation.resume(throwing: error)
                })
            }
        }
        guard let lobby = lobby(from: snapshot.value, key: key) else {
            let error = NSError(
                domain: "IOSMultiplayerRepository",
                code: 1,
                userInfo: [NSLocalizedDescriptionKey: "Failed to start game."]
            )
            logFirebaseError("Database.startGame.readLobby", error)
            throw error
        }

        let gameID = UUID().uuidString
        let players = lobby.players.shuffled().enumerated().map { index, user in
            Player(
                id: Int64(index),
                user: user,
                currentScore: 0,
                isWinner: false,
                boltCount: 0,
                hasPassedStartLimit: false,
                diceSkin: DiceSkin.standard
            )
        }
        let game = RemoteGame(
            id: Int64(lobby.id) ?? 0,
            settings: lobby.settings,
            players: players,
            host: Auth.auth().currentUser?.uid ?? "",
            key: gameID,
            currentPlayerIndex: 0,
            currentTurn: [],
            currentRoll: nil,
            rollAbility: RollAbility.required,
            buttons: [GameButton.rollTheDice],
            messagesToShow: [],
            reaction: nil,
            onlinePlayerIds: [],
            finishedAt: nil,
            achievementTurn: nil,
            lastGameplayAt: nil,
            lobbyCode: lobby.id
        ).startAchievementRound(isRematch: false)

        try await databaseOperation("startGame.writeGame") {
            try await Database.database().reference()
                .child(FirebasePath.games)
                .child(gameID)
                .setValue(dictionary(from: game))
        }
        try await databaseOperation("startGame.linkLobby") {
            try await lobbyReference.child(FirebasePath.game).setValue(gameID)
        }
        try await databaseOperation("startGame.removeLobby") {
            try await lobbyReference.removeValue()
        }
    }
    
    override func userGames() -> any Kotlinx_coroutines_coreFlow {
        let bridge = GameListFlowBridge()
        let currentUserId = Auth.auth().currentUser?.uid ?? ""
        let reference = Database.database().reference().child(FirebasePath.games)

        reference.observe(.value, with: { [weak self] snapshot in
            guard let self else {
                return
            }
            guard !currentUserId.isEmpty else {
                bridge.emit(games: [])
                return
            }

            let games = snapshot.children.allObjects.compactMap { child -> RemoteGame? in
                guard let childSnapshot = child as? DataSnapshot,
                      let game = self.game(from: childSnapshot.firebaseDictionary, key: childSnapshot.key),
                      game.players.contains(where: { $0.user.id == currentUserId }) else {
                    return nil
                }

                return game
            }

            bridge.emit(games: games)
        }, withCancel: { error in
            logFirebaseError("Database.userGames", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow
    }
    
    override func observeGame(key: String) -> any Kotlinx_coroutines_coreFlow {
        let bridge = GameFlowBridge()
        guard Auth.auth().currentUser != nil else {
            return bridge.flow
        }

        let reference = Database.database().reference()
            .child(FirebasePath.games)
            .child(key)

        reference.observe(.value, with: { [weak self] snapshot in
            guard let self, let game = self.game(from: snapshot.firebaseDictionary, key: snapshot.key) else {
                NSLog("[ThousandFirebase] Database.observeGame failed: missing or invalid game data")
                bridge.closeWithError(message: "Failed to fetch game")
                return
            }

            bridge.emit(game: game)
        }, withCancel: { error in
            logFirebaseError("Database.observeGame", error)
            bridge.closeWithError(message: error.localizedDescription)
        })

        return bridge.flow
    }
    
    override func updateGame(game: RemoteGame) async throws {
        try await databaseOperation("updateGame") {
            try await Database.database().reference()
                .child(FirebasePath.games)
                .child(game.key)
                .updateChildValues(updateDictionary(from: game))
        }
    }

    override func updatePlayerDiceSkin(game: RemoteGame, skin: DiceSkin) async throws {
        guard let userId = Auth.auth().currentUser?.uid,
              let path = FirebaseGameMapper.shared.diceSkinPath(game: game, userId: userId) else {
            return
        }
        try await databaseOperation("updatePlayerDiceSkin") {
            try await Database.database().reference()
                .child(FirebasePath.games)
                .child(game.key)
                .child(path)
                .setValue(skin.storageId)
        }
    }

    override func sendReaction(gameKey: String, reaction: UserReaction) async throws {
        try await databaseOperation("sendReaction") {
            try await Database.database().reference()
                .child(FirebasePath.games)
                .child(gameKey)
                .child(FirebaseGameKey.reaction)
                .setValue(swiftDictionary(from: FirebaseGameMapper.shared.reactionDictionary(from: reaction)))
        }
    }

    override func updatePlayerOnlineStatus(gameKey: String, isOnline: Bool) async throws {
        guard let user = Auth.auth().currentUser else {
            return
        }
        
        try await databaseOperation("updatePlayerOnlineStatus") {
            try await Database.database().reference()
                .child(FirebasePath.games)
                .child(gameKey)
                .child(FirebaseGameKey.onlinePlayerIds)
                .child(user.uid)
                .setValue(isOnline)
        }
    }
    
    override func saveGameResult(game: RemoteGame) async throws -> FinishedGameSaveResult? {
        guard game.isFinished() else {
            return nil
        }

        let gameReference = Database.database().reference().child(FirebasePath.games).child(game.key)
        var updates = updateDictionary(from: game)
        updates[FirebaseGameKey.finishedAt] = ServerValue.timestamp()
        // Firebase validates the transition from an active game when it commits the update.
        do {
            try await databaseOperation("saveGameResult.write") {
                try await gameReference.updateChildValues(updates)
            }
        } catch {
            let latest = try await databaseOperation("saveGameResult.readAfterWriteFailure") {
                try await gameReference.getData()
            }
            guard let savedGame = self.game(from: latest.value, key: game.key),
                  savedGame.isFinished(),
                  savedGame.currentPlayerIndex < 0 else {
                throw error
            }
            return FinishedGameSaveResult(game: savedGame, newlyFinished: false)
        }

        return FinishedGameSaveResult(game: game, newlyFinished: true)
    }

    override func deleteGamePlatform(key: String, onComplete: @escaping (String?) -> Void) {
        Database.database().reference()
            .child(FirebasePath.games)
            .child(key)
            .removeValue { error, _ in
                if let error {
                    logFirebaseError("Database.deleteGame", error)
                }
                onComplete(error?.localizedDescription)
            }
    }

}
