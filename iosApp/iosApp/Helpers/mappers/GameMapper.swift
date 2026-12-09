import ComposeApp

extension IOSMultiplayerRepository {
    func dictionary(from game: RemoteGame) -> [String: Any] {
        swiftDictionary(from: FirebaseGameMapper.shared.creationDictionary(from: game))
    }

    func updateDictionary(from game: RemoteGame) -> [String: Any] {
        var dictionary = swiftDictionary(from: FirebaseGameMapper.shared.dictionary(from: game))
        dictionary.removeValue(forKey: FirebaseGameKey.onlinePlayerIds)
        dictionary.removeValue(forKey: "memberIds")
        dictionary.removeValue(forKey: "players")
        let players = FirebaseGameMapper.shared.playerUpdates(from: game)
        for (path, value) in swiftDictionary(from: players) {
            dictionary[path] = value
        }
        dictionary.removeValue(forKey: FirebaseGameKey.reaction)
        if !game.isFinished() && game.finishedAt != nil {
            dictionary[FirebaseGameKey.finishedAt] = NSNull()
        }

        if game.currentRoll == nil {
            dictionary[FirebaseGameKey.currentRoll] = NSNull()
        }

        if game.reaction == nil {
            dictionary[FirebaseGameKey.reaction] = NSNull()
        }

        return dictionary
    }

    func game(from value: Any?, key: String?) -> RemoteGame? {
        FirebaseGameMapper.shared.game(from: firebaseDictionary(from: value), key: key)
    }

    func gamePlayers(from value: Any?, key: String?) -> [Player] {
        guard let dictionary = firebaseDictionary(from: ["players": value as Any]),
              let game = FirebaseGameMapper.shared.game(from: dictionary, key: key) else {
            return []
        }

        return game.players
    }

    func gamePlayer(from dictionary: [String: Any]) -> Player {
        FirebasePlayerMapper.shared.player(from: dictionary)
    }
}
