package com.alextos.thousand.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alextos.thousand.application.theme.AppColors
import com.alextos.thousand.application.theme.AppDimens
import com.alextos.thousand.application.theme.AppShapes
import com.alextos.thousand.domain.models.*
import org.jetbrains.compose.resources.painterResource
import thousand.composeapp.generated.resources.*

val User.appearanceColor: Color get() = Color(0xFF000000 or color.hex.removePrefix("#").toLong(16))

@Composable
fun PlayerAvatarView(user: User, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Image(
        painterResource(if (user.kind == UserKind.Bot) Res.drawable.avatar_robot else when (user.avatar) {
            PlayerAvatar.Neutral -> Res.drawable.avatar_neutral
            PlayerAvatar.Male -> Res.drawable.avatar_male
            PlayerAvatar.Female -> Res.drawable.avatar_female
            PlayerAvatar.MaleBearded -> Res.drawable.avatar_malebearded
            PlayerAvatar.FemaleBraided -> Res.drawable.avatar_femalebraided
        }),
        contentDescription = null,
        modifier = modifier.size(size).clip(CircleShape).background(user.appearanceColor)
            .border(1.dp, user.appearanceColor, CircleShape).padding(4.dp),
    )
}

@Composable
fun PlayerAvatarPicker(
    selected: PlayerAvatar,
    onSelect: (PlayerAvatar) -> Unit,
    enabled: Boolean = true,
) {
    Column(Modifier.fillMaxWidth().selectableGroup(), horizontalAlignment = Alignment.CenterHorizontally) {
        listOf(
            PlayerAvatar.Male, PlayerAvatar.Neutral, PlayerAvatar.Female,
            PlayerAvatar.MaleBearded, PlayerAvatar.FemaleBraided,
        ).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
                row.forEach { avatar ->
                    val isSelected = selected == avatar
                    val label = when (avatar) {
                        PlayerAvatar.Neutral -> "Нейтральный"
                        PlayerAvatar.Male -> "Мужской"
                        PlayerAvatar.Female -> "Женский"
                        PlayerAvatar.MaleBearded -> "Мужской с бородой"
                        PlayerAvatar.FemaleBraided -> "Женский с косичками"
                    }
                    Column(Modifier.width(72.dp).clip(AppShapes.Row)
                        .selectable(selected = isSelected, enabled = enabled, role = Role.RadioButton) { onSelect(avatar) }
                        .semantics { contentDescription = label }
                        .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayerAvatarView(User("avatar-choice", "", UserKind.MainUser, avatar = avatar),
                            Modifier.border(if (isSelected) 3.dp else AppDimens.BorderSubtle,
                                if (isSelected) AppColors.Accent else AppColors.OutlineSubtle, CircleShape), size = if (isSelected) 64.dp else 52.dp)
                    }
                }
            }
        }
    }
}
