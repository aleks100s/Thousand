package com.alextos.thousand.domain.models

enum class AchievementId(
    val storageId: String,
    val image: AchievementImage,
    val diceSkinReward: DiceSkin = DiceSkin.Inverted,
) {
    MultiplayerWin("multiplayer_win", AchievementImage.Win, diceSkinReward = DiceSkin.Starry),
    BotWin("bot_win", AchievementImage.Win, diceSkinReward = DiceSkin.Iron),
    WinWithinTenTurns("win_within_ten_turns", AchievementImage.Win, diceSkinReward = DiceSkin.Flower),
    WinOnFirstTurn("win_on_first_turn", AchievementImage.Win, diceSkinReward = DiceSkin.Mummy),
    TurnScore200("turn_score_200", AchievementImage.Score, diceSkinReward = DiceSkin.Classic),
    TurnScore300("turn_score_300", AchievementImage.Score, diceSkinReward = DiceSkin.Mystic),
    TurnScore400("turn_score_400", AchievementImage.Score),
    TurnScore500("turn_score_500", AchievementImage.Score, diceSkinReward = DiceSkin.Winter),
    TurnScore600("turn_score_600", AchievementImage.Score, diceSkinReward = DiceSkin.Standard),
    TurnScore700("turn_score_700", AchievementImage.Score, diceSkinReward = DiceSkin.Standard),
    TurnScore800("turn_score_800", AchievementImage.Score, diceSkinReward = DiceSkin.Standard),
    TurnScore900("turn_score_900", AchievementImage.Score, diceSkinReward = DiceSkin.Standard),
    TurnScore1000("turn_score_1000", AchievementImage.Score, diceSkinReward = DiceSkin.Fire),
    PlayedGames5("played_games_5", AchievementImage.PlayedGames, diceSkinReward = DiceSkin.Standard),
    PlayedGames10("played_games_10", AchievementImage.PlayedGames, diceSkinReward = DiceSkin.Standard),
    PlayedGames25("played_games_25", AchievementImage.PlayedGames, diceSkinReward = DiceSkin.Standard),
    PlayedGames50("played_games_50", AchievementImage.PlayedGames, diceSkinReward = DiceSkin.Standard),
    PlayedGames100("played_games_100", AchievementImage.PlayedGames, diceSkinReward = DiceSkin.Standard),
    GameScoreMinus1000("game_score_minus_1000", AchievementImage.Score, diceSkinReward = DiceSkin.Rotten),
    GameScore2000("game_score_2000", AchievementImage.Score, diceSkinReward = DiceSkin.Shine),
    WinAfterPit("win_after_pit", AchievementImage.Win, diceSkinReward = DiceSkin.Monster),
    TwoPitFalls("two_pit_falls", AchievementImage.Score, diceSkinReward = DiceSkin.Luck),
    RollChain5("roll_chain_5", AchievementImage.Chain, diceSkinReward = DiceSkin.Red),
    RollChain10("roll_chain_10", AchievementImage.Chain, diceSkinReward = DiceSkin.Wooden),
    FinishWithoutZero("finish_without_zero", AchievementImage.Zero, diceSkinReward = DiceSkin.Leopard),
    FiveTwos("five_twos", AchievementImage.Twos, diceSkinReward = DiceSkin.Fluffy),
    FiveThrees("five_threes", AchievementImage.Threes, diceSkinReward = DiceSkin.Plush),
    FiveFours("five_fours", AchievementImage.Fours, diceSkinReward = DiceSkin.Bone),
    FiveFives("five_fives", AchievementImage.Fives, diceSkinReward = DiceSkin.Toy),
    FiveSixes("five_sixes", AchievementImage.Sixes, diceSkinReward = DiceSkin.Glass),
    FiveOnes("five_ones", AchievementImage.Ones, diceSkinReward = DiceSkin.Love),
    ;

    companion object {
        fun fromStorageId(value: String): AchievementId? =
            entries.firstOrNull { it.storageId == value }
    }
}
