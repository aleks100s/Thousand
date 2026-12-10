package com.alextos.thousand.presentation.menu.multiplayer.player_profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alextos.thousand.application.theme.AppColors
import com.alextos.thousand.application.theme.AppShapes
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.DieValue
import com.alextos.thousand.domain.service.DiceSkinSelection
import com.alextos.thousand.presentation.components.AppBottomSheet
import com.alextos.thousand.presentation.components.AppButton
import com.alextos.thousand.presentation.components.SingleDieView
import com.alextos.thousand.presentation.components.appPanel
import com.alextos.thousand.presentation.components.dice.DiceSceneBounds
import com.alextos.thousand.presentation.components.dice.DiceSceneConfiguration
import com.alextos.thousand.presentation.components.dice.DiceSceneCoordinator
import com.alextos.thousand.presentation.components.dice.DiceScenePhase
import com.alextos.thousand.presentation.components.dice.DiceSceneSurface
import org.jetbrains.compose.resources.stringResource
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.dice_skin_already_in_use
import thousand.composeapp.generated.resources.dice_skin_bone
import thousand.composeapp.generated.resources.dice_skin_brick
import thousand.composeapp.generated.resources.dice_skin_brass
import thousand.composeapp.generated.resources.dice_skin_building_blocks
import thousand.composeapp.generated.resources.dice_skin_cake
import thousand.composeapp.generated.resources.dice_skin_classic
import thousand.composeapp.generated.resources.dice_skin_digital
import thousand.composeapp.generated.resources.dice_skin_fire
import thousand.composeapp.generated.resources.dice_skin_flower
import thousand.composeapp.generated.resources.dice_skin_fluffy
import thousand.composeapp.generated.resources.dice_skin_glass
import thousand.composeapp.generated.resources.dice_skin_inverted
import thousand.composeapp.generated.resources.dice_skin_iron
import thousand.composeapp.generated.resources.dice_skin_leopard
import thousand.composeapp.generated.resources.dice_skin_love
import thousand.composeapp.generated.resources.dice_skin_luck
import thousand.composeapp.generated.resources.dice_skin_locked
import thousand.composeapp.generated.resources.dice_skin_monster
import thousand.composeapp.generated.resources.dice_skin_mummy
import thousand.composeapp.generated.resources.dice_skin_mystic
import thousand.composeapp.generated.resources.dice_skin_plush
import thousand.composeapp.generated.resources.dice_skin_red
import thousand.composeapp.generated.resources.dice_skin_rotten
import thousand.composeapp.generated.resources.dice_skin_roman
import thousand.composeapp.generated.resources.dice_skin_shine
import thousand.composeapp.generated.resources.dice_skin_save_error
import thousand.composeapp.generated.resources.dice_skin_standard
import thousand.composeapp.generated.resources.dice_skin_spider
import thousand.composeapp.generated.resources.dice_skin_space
import thousand.composeapp.generated.resources.dice_skin_starry
import thousand.composeapp.generated.resources.dice_skin_toy
import thousand.composeapp.generated.resources.dice_skin_transparent
import thousand.composeapp.generated.resources.dice_skin_use_in_games
import thousand.composeapp.generated.resources.dice_skin_winter
import thousand.composeapp.generated.resources.dice_skin_wooden
import thousand.composeapp.generated.resources.dice_skins_title

private val previewFace = DieValue.SIX

@Composable
internal fun DiceSkinCarousel(
    selection: DiceSkinSelection,
    enabled: Boolean,
    saveFailed: Boolean,
    onSelect: (DiceSkin) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.dice_skins_title),
            color = AppColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(selection.available.toList(), key = { it.storageId }) { skin ->
                val active = skin == selection.active
                Box(
                    modifier = Modifier.width(136.dp)
                        .appPanel(outline = if (active) AppColors.Highlight else AppColors.OutlineSubtle)
                        .selectable(selected = active, enabled = enabled, role = Role.RadioButton) { onSelect(skin) }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SingleDieView(Modifier.size(40.dp), previewFace, skin, contentDescription = null)
                        Text(
                            text = skin.displayName(),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (active) {
                        Text(
                            "✓",
                            modifier = Modifier.align(Alignment.TopEnd).clearAndSetSemantics {},
                            color = AppColors.Highlight,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        if (saveFailed) DiceSkinSaveError()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiceSkinRewardSheet(
    skin: DiceSkin,
    active: DiceSkin,
    isAvailable: Boolean,
    isSaving: Boolean,
    saveFailed: Boolean,
    onUse: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = skin.displayName(),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            DiceSkinPreview(skin)
            if (saveFailed) DiceSkinSaveError()
            AppButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = isAvailable && skin != active && !isSaving,
                onClick = onUse,
            ) {
                Text(stringResource(
                    when {
                        !isAvailable -> Res.string.dice_skin_locked
                        skin == active -> Res.string.dice_skin_already_in_use
                        else -> Res.string.dice_skin_use_in_games
                    },
                ))
            }
        }
    }
}

@Composable
private fun DiceSkinPreview(skin: DiceSkin) {
    val coordinator = remember(skin) {
        DiceSceneCoordinator {}.apply { startPreview(previewFace.value) }
    }
    val state by coordinator.state.collectAsState()
    Box(
        modifier = Modifier.fillMaxWidth().height(220.dp).clip(AppShapes.Panel),
        contentAlignment = Alignment.Center,
    ) {
        DiceSceneSurface(
            coordinator = coordinator,
            state = state,
            configuration = DiceSceneConfiguration(
                request = state.request,
                background = "transparent",
                bounds = DiceSceneBounds(.08f, .08f, .92f, .92f),
                active = state.active,
                skin = skin,
                isPreview = true,
            ),
            modifier = Modifier.fillMaxSize(),
        )
        if (!state.ready || state.phase == DiceScenePhase.Error) {
            SingleDieView(Modifier.size(84.dp), previewFace, skin, contentDescription = null)
        }
    }
}

@Composable
private fun DiceSkin.displayName(): String = stringResource(
    when (this) {
        DiceSkin.Standard -> Res.string.dice_skin_standard
        DiceSkin.Inverted -> Res.string.dice_skin_inverted
        DiceSkin.Wooden -> Res.string.dice_skin_wooden
        DiceSkin.Red -> Res.string.dice_skin_red
        DiceSkin.Starry -> Res.string.dice_skin_starry
        DiceSkin.Winter -> Res.string.dice_skin_winter
        DiceSkin.Roman -> Res.string.dice_skin_roman
        DiceSkin.Digital -> Res.string.dice_skin_digital
        DiceSkin.Spider -> Res.string.dice_skin_spider
        DiceSkin.Space -> Res.string.dice_skin_space
        DiceSkin.Brick -> Res.string.dice_skin_brick
        DiceSkin.Cake -> Res.string.dice_skin_cake
        DiceSkin.Brass -> Res.string.dice_skin_brass
        DiceSkin.BuildingBlocks -> Res.string.dice_skin_building_blocks
        DiceSkin.Fire -> Res.string.dice_skin_fire
        DiceSkin.Iron -> Res.string.dice_skin_iron
        DiceSkin.Rotten -> Res.string.dice_skin_rotten
        DiceSkin.Shine -> Res.string.dice_skin_shine
        DiceSkin.Monster -> Res.string.dice_skin_monster
        DiceSkin.Classic -> Res.string.dice_skin_classic
        DiceSkin.Mystic -> Res.string.dice_skin_mystic
        DiceSkin.Fluffy -> Res.string.dice_skin_fluffy
        DiceSkin.Plush -> Res.string.dice_skin_plush
        DiceSkin.Bone -> Res.string.dice_skin_bone
        DiceSkin.Toy -> Res.string.dice_skin_toy
        DiceSkin.Glass -> Res.string.dice_skin_glass
        DiceSkin.Transparent -> Res.string.dice_skin_transparent
        DiceSkin.Love -> Res.string.dice_skin_love
        DiceSkin.Flower -> Res.string.dice_skin_flower
        DiceSkin.Mummy -> Res.string.dice_skin_mummy
        DiceSkin.Luck -> Res.string.dice_skin_luck
        DiceSkin.Leopard -> Res.string.dice_skin_leopard
    },
)

@Composable
private fun DiceSkinSaveError() {
    Text(stringResource(Res.string.dice_skin_save_error), color = MaterialTheme.colorScheme.error)
}
