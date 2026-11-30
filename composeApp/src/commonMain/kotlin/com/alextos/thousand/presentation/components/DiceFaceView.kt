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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.DieValue
import org.jetbrains.compose.resources.imageResource
import thousand.composeapp.generated.resources.Res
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
    val winter = skin == DiceSkin.Winter
    val frost = if (winter) imageResource(Res.drawable.winter_dice_frost) else null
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
                colors = if (winter) listOf(Color(0xFF3969AE), Color(0xFF163C78))
                else listOf(Color(0xFF303134), Color(0xFF0A0A0C)),
                start = faceOrigin,
                end = faceOrigin + Offset(side, side),
            )
            val pipRadius = side * if (winter) .075f else .105f
            val pips = Path().apply {
                pipPositions.getValue(dieValue).forEach { position ->
                    val center = faceOrigin + position * side
                    if (winter) {
                        addOval(Rect(center = center, radius = pipRadius))
                    } else {
                        starPoints.forEachIndexed { index, vertex ->
                            val point = center + vertex * pipRadius
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                        close()
                    }
                }
            }
            val pipColor = if (winter) Color(0xFF8DE2FF) else Color(0xFFFFC656)
            val textureOffset = IntOffset(faceOrigin.x.roundToInt(), faceOrigin.y.roundToInt())
            val textureSize = IntSize(side.roundToInt(), side.roundToInt())
            onDrawBehind {
                drawPath(faceOutline, faceBrush)
                if (frost != null) {
                    clipPath(faceOutline) {
                        drawImage(frost, dstOffset = textureOffset, dstSize = textureSize)
                    }
                }
                drawPath(pips, pipColor)
            }
        },
    )
}
