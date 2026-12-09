package com.alextos.thousand.presentation.menu

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import thousand.composeapp.generated.resources.*

private data class FloatingDie(
    val image: DrawableResource,
    val x: Float,
    val topY: Float,
    val bottomY: Float,
    val size: Float,
    val durationMillis: Int,
    val phaseMillis: Int,
)

private val floatingDice = listOf(
    FloatingDie(Res.drawable.main_die_1, .17f, .31f, .66f, .19f, 1650, 0),
    FloatingDie(Res.drawable.main_die_2, .35f, .13f, .64f, .135f, 2300, 760),
    FloatingDie(Res.drawable.main_die_3, .52f, .27f, .69f, .17f, 1950, 1200),
    FloatingDie(Res.drawable.main_die_4, .70f, .09f, .65f, .12f, 2850, 430),
    FloatingDie(Res.drawable.main_die_5, .84f, .33f, .68f, .15f, 3250, 1900),
)

private val heroDimFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToScale(0.8f, 0.8f, 0.8f, 1f) },
)

/** Decorative artwork only: cached images move in the draw phase, without relayout per frame. */
@Composable
internal fun MenuHero(modifier: Modifier, horizontalPadding: Dp) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        if (maxHeight < 48.dp || maxWidth < 48.dp) return@BoxWithConstraints
        val diceWidth = minOf(maxWidth - 24.dp, maxHeight * (360f / 280f))
        val height = diceWidth * (280f / 360f)
        val diceLeft = (maxWidth - diceWidth) / 2
        val table = painterResource(Res.drawable.table)
        val tableAspectRatio = table.intrinsicSize.width / table.intrinsicSize.height
        val tableWidth = minOf(maxWidth - horizontalPadding * 2, height * tableAspectRatio)
        val transition = if (lifecycleState.isAtLeast(Lifecycle.State.RESUMED)) {
            rememberInfiniteTransition(label = "Floating menu dice")
        } else null
        Box(Modifier.fillMaxWidth().height(height).blur(2.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)) {
            Image(
                table, contentDescription = null,
                modifier = Modifier.align(Alignment.BottomCenter).width(tableWidth).aspectRatio(tableAspectRatio),
                contentScale = ContentScale.Fit,
                colorFilter = heroDimFilter,
            )
            floatingDice.forEachIndexed { index, die ->
                key(die.image) {
                    val movement = transition?.animateFloat(
                        initialValue = -1f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(die.durationMillis, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(die.phaseMillis, StartOffsetType.FastForward),
                        ),
                        label = "Die ${die.durationMillis}",
                    )
                    val rotation = transition?.animateFloat(
                        initialValue = 0f,
                        targetValue = if (index % 2 == 0) 360f else -360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(die.durationMillis * 2, easing = LinearEasing),
                            initialStartOffset = StartOffset(die.phaseMillis, StartOffsetType.FastForward),
                        ),
                        label = "Die rotation $index",
                    )
                    val side = diceWidth * die.size / 2
                    val centerY = height * ((die.topY + die.bottomY) / 2)
                    val amplitude = height * ((die.bottomY - die.topY) / 2)
                    Image(
                        painterResource(die.image), contentDescription = null,
                        modifier = Modifier.offset(diceLeft + diceWidth * die.x - side / 2, centerY - side / 2)
                            .size(side).graphicsLayer {
                                translationY = (movement?.value ?: 0f) * amplitude.toPx()
                                rotationZ = rotation?.value ?: 0f
                            },
                        contentScale = ContentScale.Fit,
                        colorFilter = heroDimFilter,
                    )
                }
            }
        }
    }
}
