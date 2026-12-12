package com.alextos.thousand.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.alextos.thousand.application.theme.AppColors
import com.alextos.thousand.domain.service.DiceHapticPattern
import com.alextos.thousand.domain.service.DiceHapticsService
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.rules_flag
import thousand.composeapp.generated.resources.statistics_emoji_events
import kotlin.random.Random

/** Only celebrate games that were in progress while this screen was open. */
@Composable
internal fun GameFinishEffect(
    isFinished: Boolean,
    isVictory: Boolean,
    winnerName: String? = null,
) {
    var pending by remember { mutableStateOf(false) }
    if (!isFinished) {
        SideEffect { pending = true }
        return
    }
    if (!pending) return

    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val haptics = koinInject<DiceHapticsService>()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(lifecycleState) {
        if (lifecycleState == Lifecycle.State.RESUMED) {
            haptics.play(if (isVictory) DiceHapticPattern.Victory else DiceHapticPattern.Defeat)
            try {
                progress.animateTo(1f, tween(if (isVictory) 1800 else 1300, easing = LinearEasing))
            } finally {
                // With system animations disabled, the haptics can outlast the visual effect.
                if (!isActive) haptics.cancel()
            }
        }
        pending = false
    }

    val accent = if (isVictory) AppColors.Highlight else AppColors.ChartBlue
    Box(Modifier.fillMaxSize().zIndex(2f), contentAlignment = Alignment.Center) {
        FinishParticles(isVictory) { progress.value }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 300.dp).graphicsLayer {
                val t = progress.value
                val enter = (t / 0.18f).coerceAtMost(1f)
                alpha = minOf(enter, (1f - t) * 4f)
                scaleX = if (isVictory) 0.3f + 0.7f * EaseOutBack.transform(enter) else 1f
                scaleY = scaleX
                translationY = if (isVictory) -12.dp.toPx() * t else 36.dp.toPx() * (t - 0.5f)
            }.appPanel(accent).padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(if (isVictory) Res.drawable.statistics_emoji_events else Res.drawable.rules_flag),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(56.dp),
            )
            if (winnerName != null) {
                Text(
                    winnerName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class Particle(
    val x: Float = Random.nextFloat(),
    val y: Float = Random.nextFloat(),
    val delay: Float = Random.nextFloat() * 0.18f,
    val spin: Float = Random.nextFloat() * 720f - 360f,
)

@Composable
private fun FinishParticles(victory: Boolean, progress: () -> Float) {
    val particles = remember { List(if (victory) 72 else 36) { Particle() } }
    val colors = remember { listOf(AppColors.Highlight, AppColors.ActionBottom, AppColors.Positive, AppColors.Purple, AppColors.Accent) }
    Canvas(Modifier.fillMaxSize()) {
        val time = progress()
        particles.forEachIndexed { index, particle ->
            val t = (time - particle.delay) / (1f - particle.delay)
            if (t <= 0f) return@forEachIndexed
            val alpha = minOf(1f, t * 10f, (1f - t) * 3f)
            if (victory) {
                val x = center.x + (particle.x - 0.5f) * size.width * 1.4f * (2f - t) * t
                val y = center.y + size.height * t * (1.6f * t - 0.65f - particle.y * 1.2f)
                val point = Offset(x, y)
                rotate(particle.spin * t, point) {
                    drawRect(colors[index % colors.size], point, Size(6.dp.toPx(), 12.dp.toPx()), alpha)
                }
            } else {
                val fall = size.height * (t - 0.5f) * 0.7f
                val point = Offset(size.width * particle.x - fall * 0.2f, size.height * particle.y + fall)
                drawLine(
                    AppColors.ChartBlue, point, point + Offset(-4.dp.toPx(), 20.dp.toPx()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round, alpha = alpha * 0.5f,
                )
            }
        }
    }
}
