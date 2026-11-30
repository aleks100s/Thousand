package com.alextos.thousand.presentation.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.alextos.thousand.domain.models.DieValue
import kotlin.math.PI
import kotlin.math.cos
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

private val starPositions = mapOf(
    DieValue.ONE to listOf(center),
    DieValue.TWO to listOf(topLeft, bottomRight),
    DieValue.THREE to listOf(topLeft, center, bottomRight),
    DieValue.FOUR to listOf(topLeft, topRight, bottomLeft, bottomRight),
    DieValue.FIVE to listOf(topLeft, topRight, center, bottomLeft, bottomRight),
    DieValue.SIX to listOf(topLeft, topRight, Offset(.27f, .5f), Offset(.73f, .5f), bottomLeft, bottomRight),
)

@Composable
internal fun StarryDieFace(modifier: Modifier, dieValue: DieValue, description: String?) {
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
            val faceBrush = Brush.linearGradient(
                colors = listOf(Color(0xFF303134), Color(0xFF0A0A0C)),
                start = faceOrigin,
                end = faceOrigin + Offset(side, side),
            )
            val stars = Path().apply {
                starPositions.getValue(dieValue).forEach { position ->
                    val center = faceOrigin + position * side
                    starPoints.forEachIndexed { index, vertex ->
                        val point = center + vertex * (side * .105f)
                        if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                    }
                    close()
                }
            }
            onDrawBehind {
                drawRoundRect(faceBrush, topLeft = faceOrigin, size = faceSize, cornerRadius = corner)
                drawPath(stars, Color(0xFFFFC656))
            }
        },
    )
}
