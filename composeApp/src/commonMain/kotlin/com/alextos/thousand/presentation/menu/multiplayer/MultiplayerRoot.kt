package com.alextos.thousand.presentation.menu.multiplayer

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.alextos.thousand.common.horizontalTransition
import com.alextos.thousand.presentation.menu.multiplayer.create_lobby.CreateLobbyScreen
import com.alextos.thousand.presentation.menu.multiplayer.multiplayer_game.MultiplayerGameScreen

@Composable
fun MultiplayerRoot(
    goBack: () -> Unit,
    invitationCode: String? = null,
    invitationId: Long = 0,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = MultiplayerRoute.Multiplayer,
    ) {
        horizontalTransition<MultiplayerRoute.Multiplayer> {
            MultiplayerScreen(
                invitationCode = invitationCode,
                invitationId = invitationId,
                goBack = goBack,
                openCreateLobby = {
                    navController.navigate(MultiplayerRoute.CreateLobby)
                },
                openGame = { key -> navController.navigate(MultiplayerRoute.Game(key)) },
            )
        }
        horizontalTransition<MultiplayerRoute.CreateLobby> {
            CreateLobbyScreen(
                goBack = { navController.popBackStack() },
                openLobby = { key ->
                    navController.navigate(MultiplayerRoute.Game(key)) {
                        popUpTo(MultiplayerRoute.Multiplayer)
                    }
                },
            )
        }
        horizontalTransition<MultiplayerRoute.Game> {
            MultiplayerGameScreen(goBack = { navController.popBackStack() })
        }
    }
}
