package com.alextos.thousand.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.DieValue
import org.jetbrains.compose.resources.imageResource
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.fire_dice_flames
import thousand.composeapp.generated.resources.iron_dice_surface
import thousand.composeapp.generated.resources.winter_dice_frost
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val starPoints = List(10) { index ->
    val angle = index * PI / 5 - PI / 2
    val radius = if (index % 2 == 0) 1f else .44f
    Offset(cos(angle).toFloat() * radius, sin(angle).toFloat() * radius)
}

private val boltHeadPoints = List(6) { index ->
    val angle = index * PI / 3 - PI / 2
    Offset(cos(angle).toFloat(), sin(angle).toFloat())
}

private val center = Offset(.5f, .5f)
private val topLeft = Offset(.27f, .25f)
private val topRight = Offset(.73f, .25f)
private val bottomLeft = Offset(.27f, .75f)
private val bottomRight = Offset(.73f, .75f)

private val pipPositions = mapOf(
    DieValue.ONE to listOf(center),
    DieValue.TWO to listOf(topLeft, bottomRight),
    DieValue.THREE to listOf(topLeft, center, bottomRight),
    DieValue.FOUR to listOf(topLeft, topRight, bottomLeft, bottomRight),
    DieValue.FIVE to listOf(topLeft, topRight, center, bottomLeft, bottomRight),
    DieValue.SIX to listOf(topLeft, topRight, Offset(.27f, .5f), Offset(.73f, .5f), bottomLeft, bottomRight),
)

@Composable
internal fun DiceFaceView(modifier: Modifier, dieValue: DieValue, skin: DiceSkin, description: String?) {
    val texture = when (skin) {
        DiceSkin.Winter -> imageResource(Res.drawable.winter_dice_frost)
        DiceSkin.Fire -> imageResource(Res.drawable.fire_dice_flames)
        DiceSkin.Iron -> imageResource(Res.drawable.iron_dice_surface)
        else -> null
    }
    val pipVertices = when (skin) {
        DiceSkin.Starry -> starPoints
        DiceSkin.Iron -> boltHeadPoints
        else -> emptyList()
    }
    val accessibility = if (description != null) Modifier.semantics {
        contentDescription = description
    } else {
        Modifier
    }
    Spacer(
        modifier = modifier.then(accessibility).drawWithCache {
            val side = size.minDimension
            val faceOrigin = Offset((size.width - side) / 2, (size.height - side) / 2)
            val faceSize = Size(side, side)
            val corner = CornerRadius(side * .18f)
            val faceOutline = Path().apply { addRoundRect(RoundRect(Rect(faceOrigin, faceSize), corner)) }
            val faceBrush = Brush.linearGradient(
                colors = when (skin) {
                    DiceSkin.Winter -> listOf(Color(0xFF3969AE), Color(0xFF163C78))
                    DiceSkin.Fire -> listOf(Color(0xFFFA9D32), Color(0xFFDE4622))
                    DiceSkin.Iron -> listOf(Color(0xFFB6BABD), Color(0xFF747A80))
                    else -> listOf(Color(0xFF303134), Color(0xFF0A0A0C))
                },
                start = faceOrigin,
                end = faceOrigin + Offset(side, side),
            )
            val pipRadius = side * when (skin) {
                DiceSkin.Starry -> .105f
                DiceSkin.Iron -> .092f
                else -> .075f
            }
            val pips = Path().apply {
                pipPositions.getValue(dieValue).forEach { position ->
                    val center = faceOrigin + position * side
                    if (pipVertices.isNotEmpty()) {
                        pipVertices.forEachIndexed { index, vertex ->
                            val point = center + vertex * pipRadius
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                        close()
                    } else {
                        addOval(Rect(center = center, radius = pipRadius))
                    }
                }
            }
            val pipColor = when (skin) {
                DiceSkin.Winter -> Color(0xFF8DE2FF)
                DiceSkin.Starry -> Color(0xFFFFC656)
                DiceSkin.Iron -> Color(0xFF555C62)
                else -> Color.Black
            }
            val textureOffset = IntOffset(faceOrigin.x.roundToInt(), faceOrigin.y.roundToInt())
            val textureSize = IntSize(side.roundToInt(), side.roundToInt())
            onDrawBehind {
                drawPath(faceOutline, faceBrush)
                if (texture != null) {
                    clipPath(faceOutline) {
                        drawImage(texture, dstOffset = textureOffset, dstSize = textureSize)
                    }
                }
                drawPath(pips, pipColor)
                if (skin == DiceSkin.Iron) {
                    drawPath(pips, Color(0xFF30353A), style = Stroke(side * .016f))
                }
            }
        },
    )
}
