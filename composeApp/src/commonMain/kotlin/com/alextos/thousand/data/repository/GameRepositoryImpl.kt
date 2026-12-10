package com.alextos.thousand.data.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.alextos.thousand.application.analytics.GameAnalytics
import com.alextos.thousand.data.ThousandDatabase
import com.alextos.thousand.data.dao.DiceRollDao
import com.alextos.thousand.data.dao.DieDao
import com.alextos.thousand.data.dao.GameDao
import com.alextos.thousand.data.dao.PlayerDao
import com.alextos.thousand.data.dao.TurnDao
import com.alextos.thousand.data.dao.TurnEffectDao
import com.alextos.thousand.data.dao.TurnResultDao
import com.alextos.thousand.data.dao.UserDao
import com.alextos.thousand.data.mappers.room.toEntity
import com.alextos.thousand.data.mappers.room.toDomain
import com.alextos.thousand.data.mappers.room.toStorageValue
import com.alextos.thousand.domain.models.AchievementId
import com.alextos.thousand.domain.models.Effect
import com.alextos.thousand.domain.models.Game
import com.alextos.thousand.domain.models.Turn
import com.alextos.thousand.domain.models.User
import com.alextos.thousand.domain.repository.GameRepository
import com.alextos.thousand.domain.service.AchievementService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepositoryImpl(
    private val database: ThousandDatabase,
    private val gameDao: GameDao,
    private val userDao: UserDao,
    private val playerDao: PlayerDao,
    private val turnDao: TurnDao,
    private val diceRollDao: DiceRollDao,
    private val dieDao: DieDao,
    private val turnEffectDao: TurnEffectDao,
    private val turnResultDao: TurnResultDao,
    private val achievementService: AchievementService,
    private val analytics: GameAnalytics,
) : GameRepository {
    override fun getAllGames(): Flow<List<Game>> {
        return gameDao.getAllGames().map { games ->
            games.map { it.toDomain() }
        }
    }

    override fun getAllUsers(): Flow<List<User>> {
        return userDao.getAllUsers().map { users ->
            users.map { it.toDomain() }
        }
    }

    override suspend fun getMainUser(): User? {
        return userDao.getMainUser()?.toDomain()
    }

    override suspend fun saveUser(user: User) {
        userDao.upsert(user.toEntity())
    }

    override suspend fun replaceUser(previous: User, new: User) {
        userDao.updateIdentity(
            previousId = previous.id,
            newId = new.id,
            newName = new.name,
        )
    }

    override suspend fun deleteUser(userId: String) {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                turnEffectDao.deleteForUserGames(userId)
                gameDao.deleteForUser(userId)
                userDao.delete(userId)
            }
        }
    }

    override suspend fun clearLocalData() {
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                gameDao.deleteAll()
                userDao.deleteAll()
            }
        }
    }

    override suspend fun createGame(game: Game): Game {
        val gameId = database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val gameId = gameDao.insert(game.toEntity())
                gameDao.upsert(game.settings.toEntity(gameId = gameId))
                playerDao.upsert(game.players.map { it.toEntity(gameId = gameId) })
                return@immediateTransaction gameId
            }
        }

        return game.copy(id = gameId)
    }

    override suspend fun saveGame(game: Game) {
        val (unlocked, turnCount) = database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val justFinished = game.finishedAt != null && gameDao.getFinishedAt(game.id) == null
                gameDao.upsert(game.toEntity())
                gameDao.upsert(game.settings.toEntity(gameId = game.id))
                playerDao.upsert(game.players.map { it.toEntity(gameId = game.id) })
                if (justFinished) {
                    val turns = getAllTurns(game.id)
                    achievementService.onLocalGameFinished(game, turns) to turns.size
                } else {
                    emptyList<AchievementId>() to null
                }
            }
        }
        achievementService.notifyUnlocked(unlocked, online = false)
        if (game.finishedAt == null) analytics.recordLocalTurn(game.id)
        turnCount?.let { analytics.localGameCompleted(game, it) }
    }

    override suspend fun getGame(id: Long): Game? {
       return gameDao.getGame(id)?.toDomain()
    }

    override suspend fun getAllTurns(gameID: Long): List<Turn> {
        return turnDao.getTurns(gameID).map {
            it.toDomain()
        }
    }

    override fun getAllTurns(): Flow<List<Turn>> {
        return turnDao.getAllTurns().map { turns ->
            turns.map { it.toDomain() }
        }
    }

    override fun getTurnEffectCount(userId: String, effect: Effect): Flow<Int> {
        return turnEffectDao.getEffectsCount(
            userId = userId,
            effectType = effect.toStorageValue(),
        )
    }

    override suspend fun saveTurn(turn: Turn, game: Game): Turn {
        val (savedTurn, unlocked) = database.useWriterConnection { transactor ->
            transactor.immediateTransaction {
                val turnId = turnDao.insert(
                    turn.toEntity(gameId = game.id)
                )

                turn.rolls.forEachIndexed { index, roll ->
                    val rollID = diceRollDao.insert(
                        roll.toEntity(
                            playerId = turn.player.id,
                            turnId = turnId,
                            order = index
                        )
                    )

                    dieDao.insert(
                        roll.dice.mapIndexed { index, die ->
                            die.toEntity(
                                playerId = turn.player.id,
                                rollId = rollID,
                                order = index
                            )
                        }
                    )
                }

                turnEffectDao.insert(
                    turn.effects.mapIndexed { index, effect ->
                        effect.toEntity(
                            turnId = turnId,
                            order = index + 1,
                        )
                    }
                )

                turnResultDao.insert(
                    turn.results.map { result ->
                        result.toEntity(turnId = turnId)
                    }
                )

                val savedTurn = turn.copy(id = turnId)
                savedTurn to achievementService.onLocalTurnSaved(game, savedTurn) { getAllTurns(game.id) }
            }
        }

        achievementService.notifyUnlocked(unlocked, online = false)
        return savedTurn
    }

    override suspend fun deleteGame(gameId: Long) {
        gameDao.delete(gameId)
    }
}
