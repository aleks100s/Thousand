package com.alextos.thousand.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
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

@Composable
fun SingleDieView(
    modifier: Modifier = Modifier.size(32.dp),
    dieValue: DieValue,
    skin: DiceSkin = DiceSkin.Standard,
    contentDescription: String? = dieValue.value.toString(),
) {
    when (skin) {
        DiceSkin.Starry, DiceSkin.Winter, DiceSkin.Fire, DiceSkin.Iron,
        DiceSkin.Rotten, DiceSkin.Shine, DiceSkin.Monster, DiceSkin.Mystic, DiceSkin.Fluffy,
        DiceSkin.Plush, DiceSkin.Bone, DiceSkin.Toy, DiceSkin.Glass, DiceSkin.Love, DiceSkin.Flower,
        DiceSkin.Mummy, DiceSkin.Luck, DiceSkin.Leopard -> {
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
