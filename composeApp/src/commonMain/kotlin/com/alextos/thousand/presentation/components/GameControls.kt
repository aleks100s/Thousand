package com.alextos.thousand.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.alextos.thousand.application.theme.AppDimens
import com.alextos.thousand.application.theme.AppShapes
import com.alextos.thousand.domain.models.Player
import org.jetbrains.compose.resources.painterResource
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.add_reaction_24px
import thousand.composeapp.generated.resources.close_24px
import thousand.composeapp.generated.resources.more_horiz_24px

private val TablePanel = Color(0xFFF4D9AA)
private val TableButtonColor = Color(0xFFFFF1D2)
private val TableOutline = Color(0xFFBC8750)
private val TableText = Color(0xFF402919)

@Composable
internal fun GameMenuButton(
    onRules: () -> Unit,
    onSettings: (() -> Unit)?,
    onScore: (() -> Unit)?,
    onExit: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    var showMenu by remember { mutableStateOf(false) }
    TableButton(
        onClick = { showMenu = true },
        modifier = Modifier.size(AppDimens.TouchTarget),
    ) {
        Icon(painterResource(Res.drawable.more_horiz_24px), contentDescription = "Меню")
    }
    if (showMenu) {
        GameFieldDialog("Меню игры", onDismissRequest = { showMenu = false }) {
            val actions = listOf("Правила" to onRules, "Настройки" to onSettings, "Счёт" to onScore, "Выйти из игры" to onExit) +
                listOfNotNull(onDelete?.let { "Удалить игру" to it })
            actions.forEach { (label, action) ->
                TableButton(
                    onClick = {
                        showMenu = false
                        action?.invoke()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = AppDimens.TouchTarget),
                    enabled = action != null,
                ) {
                    Text(label, Modifier.padding(8.dp), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
internal fun GameReactionButton(reactions: List<String>, enabled: Boolean, onReaction: (String) -> Unit) {
    var showReactions by remember { mutableStateOf(false) }
    TableButton(
        onClick = { showReactions = true },
        modifier = Modifier.size(AppDimens.TouchTarget),
        enabled = enabled,
    ) {
        Icon(painterResource(Res.drawable.add_reaction_24px), contentDescription = "Отправить реакцию")
    }
    if (showReactions) {
        GameFieldDialog("Отправить реакцию", onDismissRequest = { showReactions = false }) {
            reactions.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                    row.forEach { reaction ->
                        TableButton(
                            onClick = {
                                showReactions = false
                                onReaction(reaction)
                            },
                            modifier = Modifier.size(AppDimens.TouchTarget),
                            enabled = enabled,
                        ) {
                            Text(reaction, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GameStandingsDialog(players: List<Player>, onDismissRequest: () -> Unit) {
    GameFieldDialog("Счёт", onDismissRequest) {
        players.sortedByDescending { it.currentScore }.forEach { player ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(player.user.name, Modifier.weight(1f))
                Text(player.currentScore.toString(), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GameFieldDialog(title: String, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismissRequest) {
        AppDialogStatusBarEffect()
        Surface(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            shape = AppShapes.Panel,
            color = TablePanel,
            contentColor = TableText,
            border = BorderStroke(1.dp, TableOutline),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismissRequest) {
                        Icon(painterResource(Res.drawable.close_24px), contentDescription = "Закрыть")
                    }
                }
                content()
            }
        }
    }
}

@Composable
private fun TableButton(onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = AppShapes.Panel,
        color = if (enabled) TableButtonColor else TablePanel,
        contentColor = if (enabled) TableText else TableText.copy(alpha = .55f),
        border = BorderStroke(1.dp, TableOutline),
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
