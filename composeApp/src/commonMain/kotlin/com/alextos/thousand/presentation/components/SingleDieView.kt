package com.alextos.thousand.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.alextos.thousand.domain.models.DiceSkin
import com.alextos.thousand.domain.models.DieValue
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.die_5
import thousand.composeapp.generated.resources.die_4
import thousand.composeapp.generated.resources.die_1
import thousand.composeapp.generated.resources.die_6
import thousand.composeapp.generated.resources.die_3
import thousand.composeapp.generated.resources.die_2
import thousand.composeapp.generated.resources.wood_dice_grain
import kotlin.math.roundToInt

private val invertedDiceColors = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

private val redDiceColors = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToScale(.86f, .19f, .22f, 1f) },
)

// The red overlay fades to transparent on the light areas of the original die.
private val classicPipColors = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0f, 0f, 0f, 0f, 197f,
            0f, 0f, 0f, 0f, 30f,
            0f, 0f, 0f, 0f, 50f,
            -2.5f, 0f, 0f, 1f, 0f,
        ),
    ),
)

private val digitalSegments = listOf(
    Offset(.35f, .22f) to Offset(.65f, .22f),
    Offset(.69f, .26f) to Offset(.69f, .46f),
    Offset(.69f, .54f) to Offset(.69f, .74f),
    Offset(.35f, .78f) to Offset(.65f, .78f),
    Offset(.31f, .54f) to Offset(.31f, .74f),
    Offset(.31f, .26f) to Offset(.31f, .46f),
    Offset(.35f, .5f) to Offset(.65f, .5f),
)
private val digitalDigits = listOf(
    listOf(1, 2),
    listOf(0, 1, 6, 4, 3),
    listOf(0, 1, 6, 2, 3),
    listOf(5, 6, 1, 2),
    listOf(0, 5, 6, 2, 3),
    listOf(0, 5, 6, 4, 2, 3),
)

@Composable
fun SingleDieView(
    modifier: Modifier = Modifier.size(32.dp),
    dieValue: DieValue,
    skin: DiceSkin = DiceSkin.Standard,
    contentDescription: String? = dieValue.value.toString(),
) {
    if (skin == DiceSkin.Digital) {
        val accessibility = if (contentDescription != null) Modifier.semantics {
            this.contentDescription = contentDescription
        } else Modifier
        Canvas(modifier.then(accessibility)) {
            val side = size.minDimension
            val origin = Offset((size.width - side) / 2, (size.height - side) / 2)
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFF33393D), Color(0xFF101416)), origin, origin + Offset(side, side)),
                topLeft = origin,
                size = Size(side, side),
                cornerRadius = CornerRadius(side * .18f),
            )
            digitalDigits[dieValue.ordinal].forEach { index ->
                val (start, end) = digitalSegments[index]
                drawLine(Color(0xFFFF4A3E), origin + start * side, origin + end * side, side * .075f, cap = StrokeCap.Square)
            }
        }
        return
    }
    if (skin == DiceSkin.Roman) {
        val shape = RoundedCornerShape(18)
        val accessibility = if (contentDescription != null) Modifier.semantics {
            this.contentDescription = contentDescription
        } else Modifier
        BoxWithConstraints(
            modifier = modifier.then(accessibility)
                .background(Brush.linearGradient(listOf(Color(0xFF9C2630), Color(0xFF570F1C))), shape)
                .border(1.dp, Color(0xFFC79948), shape),
            contentAlignment = Alignment.Center,
        ) {
            val fontSize = with(LocalDensity.current) { (minOf(maxWidth, maxHeight) * .48f).toSp() }
            Text(
                text = listOf("I", "II", "III", "IV", "V", "VI")[dieValue.ordinal],
                modifier = Modifier.clearAndSetSemantics {},
                color = Color(0xFFFFD978),
                fontSize = fontSize,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        return
    }
    when (skin) {
        DiceSkin.Starry, DiceSkin.Winter, DiceSkin.Fire, DiceSkin.Iron,
        DiceSkin.Rotten, DiceSkin.Shine, DiceSkin.Monster, DiceSkin.Mystic, DiceSkin.Fluffy,
        DiceSkin.Plush, DiceSkin.Bone, DiceSkin.Toy, DiceSkin.Glass, DiceSkin.Love, DiceSkin.Flower,
        DiceSkin.Mummy, DiceSkin.Luck, DiceSkin.Leopard, DiceSkin.Spider, DiceSkin.Space, DiceSkin.Brick,
        DiceSkin.Cake, DiceSkin.Transparent, DiceSkin.Brass, DiceSkin.BuildingBlocks -> {
            DiceFaceView(modifier, dieValue, skin, contentDescription)
            return
        }
        else -> Unit
    }
    val painter = painterResource(
        when (dieValue) {
            DieValue.ONE -> Res.drawable.die_1
            DieValue.TWO -> Res.drawable.die_2
            DieValue.THREE -> Res.drawable.die_3
            DieValue.FOUR -> Res.drawable.die_4
            DieValue.FIVE -> Res.drawable.die_5
            DieValue.SIX -> Res.drawable.die_6
        },
    )
    if (skin == DiceSkin.Classic) {
        Box(modifier) {
            Image(painter = painter, contentDescription = contentDescription)
            Image(
                painter = painter,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                colorFilter = classicPipColors,
            )
        }
        return
    }

    val grain = if (skin == DiceSkin.Wooden) imageResource(Res.drawable.wood_dice_grain) else null
    Image(
        modifier = if (grain == null) modifier else modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val faceSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                onDrawWithContent {
                    drawContent()
                    drawImage(grain, dstSize = faceSize, blendMode = BlendMode.Modulate)
                }
            },
        colorFilter = when (skin) {
            DiceSkin.Inverted -> invertedDiceColors
            DiceSkin.Red -> redDiceColors
            else -> null
        },
        painter = painter,
        contentDescription = contentDescription,
    )
}
