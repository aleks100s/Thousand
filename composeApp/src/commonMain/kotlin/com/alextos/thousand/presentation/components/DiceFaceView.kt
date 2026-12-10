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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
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
import thousand.composeapp.generated.resources.bone_dice_surface
import thousand.composeapp.generated.resources.fire_dice_flames
import thousand.composeapp.generated.resources.flower_dice_leaves
import thousand.composeapp.generated.resources.fluffy_dice_fur
import thousand.composeapp.generated.resources.iron_dice_surface
import thousand.composeapp.generated.resources.leopard_dice_fur
import thousand.composeapp.generated.resources.monster_dice_skin
import thousand.composeapp.generated.resources.mummy_dice_bandages
import thousand.composeapp.generated.resources.plush_dice_fabric
import thousand.composeapp.generated.resources.rotten_dice_mold
import thousand.composeapp.generated.resources.shine_dice_gold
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

private val diamondPoints = listOf(Offset(0f, -1f), Offset(.9f, 0f), Offset(0f, 1f), Offset(-.9f, 0f))
private val buttonHoleOffsets = listOf(
    Offset(-.28f, -.28f), Offset(.28f, -.28f),
    Offset(-.28f, .28f), Offset(.28f, .28f),
)
private val skullPoints = listOf(
    Offset(-.92f, -.32f), Offset(-.76f, -.69f), Offset(-.43f, -.93f), Offset(0f, -1f),
    Offset(.43f, -.93f), Offset(.76f, -.69f), Offset(.92f, -.32f),
    Offset(.89f, .17f), Offset(.67f, .38f), Offset(.52f, .43f),
    Offset(.52f, .83f), Offset(.36f, .96f), Offset(-.36f, .96f), Offset(-.52f, .83f),
    Offset(-.52f, .43f), Offset(-.67f, .38f), Offset(-.89f, .17f),
)
private val skullSides = listOf(-1f, 1f)
private val flowerPetalOffsets = List(5) { index ->
    val angle = index * 2 * PI / 5 - PI / 2
    Offset(cos(angle).toFloat(), sin(angle).toFloat()) * .58f
}
private val mummyEyeOpening = listOf(
    Offset(-1f, .02f), Offset(-.72f, -.37f), Offset(-.19f, -.43f), Offset(.19f, -.52f),
    Offset(.72f, -.42f), Offset(1f, -.15f), Offset(.8f, .17f), Offset(.43f, .31f),
    Offset(-.19f, .52f), Offset(-.71f, .44f),
)
private val leopardSpotPoints = listOf(
    Offset(-.91f, -.14f), Offset(-.75f, -.53f), Offset(-.36f, -.78f), Offset(.04f, -.77f),
    Offset(.35f, -.93f), Offset(.72f, -.77f), Offset(.94f, -.42f), Offset(.85f, -.03f),
    Offset(.68f, .17f), Offset(.7f, .49f), Offset(.44f, .75f), Offset(.03f, .86f),
    Offset(-.43f, .73f), Offset(-.78f, .48f), Offset(-.99f, .13f),
)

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

private val toyFaceColors = listOf(
    Color(0xFFF87171), Color(0xFFFFD359), Color(0xFF6AD49F),
    Color(0xFF63C8F4), Color(0xFFB38CF0), Color(0xFFFF9DC4),
)

private val spaceStars = listOf(
    Offset(.12f, .20f), Offset(.32f, .12f), Offset(.55f, .19f), Offset(.78f, .12f),
    Offset(.90f, .31f), Offset(.12f, .45f), Offset(.41f, .36f), Offset(.63f, .41f),
    Offset(.85f, .55f), Offset(.19f, .65f), Offset(.48f, .62f), Offset(.71f, .70f),
    Offset(.10f, .84f), Offset(.36f, .89f), Offset(.58f, .83f), Offset(.88f, .86f),
)

@Composable
internal fun DiceFaceView(modifier: Modifier, dieValue: DieValue, skin: DiceSkin, description: String?) {
    val texture = when (skin) {
        DiceSkin.Winter -> imageResource(Res.drawable.winter_dice_frost)
        DiceSkin.Fire -> imageResource(Res.drawable.fire_dice_flames)
        DiceSkin.Iron -> imageResource(Res.drawable.iron_dice_surface)
        DiceSkin.Rotten -> imageResource(Res.drawable.rotten_dice_mold)
        DiceSkin.Shine, DiceSkin.Luck -> imageResource(Res.drawable.shine_dice_gold)
        DiceSkin.Monster -> imageResource(Res.drawable.monster_dice_skin)
        DiceSkin.Fluffy -> imageResource(Res.drawable.fluffy_dice_fur)
        DiceSkin.Plush -> imageResource(Res.drawable.plush_dice_fabric)
        DiceSkin.Bone -> imageResource(Res.drawable.bone_dice_surface)
        DiceSkin.Flower -> imageResource(Res.drawable.flower_dice_leaves)
        DiceSkin.Mummy -> imageResource(Res.drawable.mummy_dice_bandages)
        DiceSkin.Leopard -> imageResource(Res.drawable.leopard_dice_fur)
        else -> null
    }
    val pipVertices = when (skin) {
        DiceSkin.Starry -> starPoints
        DiceSkin.Iron -> boltHeadPoints
        DiceSkin.Shine -> diamondPoints
        DiceSkin.Bone -> skullPoints
        DiceSkin.Mummy -> mummyEyeOpening
        DiceSkin.Leopard -> leopardSpotPoints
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
                    DiceSkin.Winter -> listOf(Color(0xFFB8EAF3), Color(0xFF70C2D8))
                    DiceSkin.Fire -> listOf(Color(0xFFFA9D32), Color(0xFFDE4622))
                    DiceSkin.Iron -> listOf(Color(0xFFB6BABD), Color(0xFF747A80))
                    DiceSkin.Rotten -> listOf(Color(0xFFF4EEDD), Color(0xFFB6B397))
                    DiceSkin.Shine, DiceSkin.Luck -> listOf(Color(0xFFF5D47D), Color(0xFFAD7119))
                    DiceSkin.Monster -> listOf(Color(0xFF985D91), Color(0xFF482744))
                    DiceSkin.Mystic -> listOf(Color(0xFF8249B4), Color(0xFF4B2174))
                    DiceSkin.Fluffy -> listOf(Color(0xFFFFE0BF), Color(0xFFBF8967))
                    DiceSkin.Plush -> listOf(Color(0xFFBEE7DE), Color(0xFF6FAEAC))
                    DiceSkin.Bone -> listOf(Color(0xFFECDCC0), Color(0xFFBCA17E))
                    DiceSkin.Toy -> toyFaceColors[dieValue.ordinal].let { color ->
                        listOf(lerp(color, Color.White, .22f), color)
                    }
                    DiceSkin.Glass -> listOf(Color(0xD1ECFCFF), Color(0xAEA5D6E4))
                    DiceSkin.Transparent -> listOf(Color(0x24FFFFFF), Color(0x10E4F8FF))
                    DiceSkin.Love -> listOf(Color(0xFFFFDAE8), Color(0xFFF5A6C7))
                    DiceSkin.Flower -> listOf(Color(0xFF2C673C), Color(0xFF113C29))
                    DiceSkin.Mummy -> listOf(Color(0xFFE5D1AB), Color(0xFFB19473))
                    DiceSkin.Leopard -> listOf(Color(0xFFE7BE82), Color(0xFFAD713E))
                    DiceSkin.Spider -> listOf(Color(0xFFF0EDE3), Color(0xFFCAC6B9))
                    DiceSkin.Space -> listOf(Color(0xFF263B7D), Color(0xFF0B102E))
                    DiceSkin.Brick -> listOf(Color(0xFFBD6046), Color(0xFF843C30))
                    DiceSkin.Cake -> listOf(Color(0xFFFFE9CF), Color(0xFFE6B98D))
                    DiceSkin.Brass -> listOf(Color(0xFFE2BC6C), Color(0xFF755025))
                    DiceSkin.BuildingBlocks -> listOf(Color(0xFF2C9BE0), Color(0xFF07518E))
                    else -> listOf(Color(0xFF303134), Color(0xFF0A0A0C))
                },
                start = faceOrigin,
                end = faceOrigin + Offset(side, side),
            )
            val pipRadius = side * when (skin) {
                DiceSkin.Starry, DiceSkin.Shine, DiceSkin.Monster, DiceSkin.Fluffy, DiceSkin.Plush, DiceSkin.Love -> .105f
                DiceSkin.Iron, DiceSkin.Rotten -> .092f
                DiceSkin.Bone -> .111f
                DiceSkin.Flower -> .108f
                DiceSkin.Mummy -> .116f
                DiceSkin.Luck -> .11f
                DiceSkin.Leopard -> .099f
                DiceSkin.Spider -> .105f
                DiceSkin.Space -> .105f
                DiceSkin.Brick -> .105f
                DiceSkin.Cake -> .105f
                DiceSkin.Brass -> .085f
                DiceSkin.BuildingBlocks -> .095f
                else -> .075f
            }
            val pipCenters = pipPositions.getValue(dieValue).map { faceOrigin + it * side }
            val pips = Path().apply {
                pipCenters.forEach { center ->
                    if (skin == DiceSkin.Love) {
                        addHeart(center, pipRadius)
                    } else if (skin == DiceSkin.Luck) {
                        addClover(center, pipRadius)
                    } else if (skin == DiceSkin.Flower) {
                        flowerPetalOffsets.forEach { offset ->
                            addOval(Rect(center = center + offset * pipRadius, radius = pipRadius * .42f))
                        }
                    } else if (pipVertices.isNotEmpty()) {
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
            val lovePattern = if (skin == DiceSkin.Love) {
                Path().apply {
                    for (index in 0..8) {
                        val x = faceOrigin.x + side * index / 4
                        moveTo(x - side, faceOrigin.y)
                        lineTo(x, faceOrigin.y + side)
                        moveTo(x, faceOrigin.y)
                        lineTo(x - side, faceOrigin.y + side)
                    }
                }
            } else {
                null
            }
            val spiderWeb = if (skin == DiceSkin.Spider) {
                Path().apply {
                    val webCenter = faceOrigin + Offset(.15f, .15f) * side
                    for (index in 0 until 16) {
                        val angle = index * 2 * PI / 16
                        val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                        val end = webCenter + direction * side * 1.5f
                        moveTo(webCenter.x, webCenter.y)
                        lineTo(end.x, end.y)
                    }
                    for (ring in 1..13) {
                        val radius = side * ring * .105f
                        for (index in 0..16) {
                            val angle = index * 2 * PI / 16
                            val point = webCenter + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius
                            if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                        }
                        close()
                    }
                }
            } else null
            val brickJoints = if (skin == DiceSkin.Brick) {
                Path().apply {
                    for (row in 0..4) {
                        val y = faceOrigin.y + row * .25f * side
                        moveTo(faceOrigin.x, y)
                        lineTo(faceOrigin.x + side, y)
                    }
                    for (row in 0..3) {
                        val shift = if (row % 2 == 0) 0f else .25f
                        for (column in 0..2) {
                            val x = faceOrigin.x + (column * .5f + shift) * side
                            moveTo(x, faceOrigin.y + row * .25f * side)
                            lineTo(x, faceOrigin.y + (row + 1) * .25f * side)
                        }
                    }
                }
            } else null
            val cakeIcing = if (skin == DiceSkin.Cake) {
                Path().apply {
                    moveTo(faceOrigin.x, faceOrigin.y)
                    lineTo(faceOrigin.x + side, faceOrigin.y)
                    lineTo(faceOrigin.x + side, faceOrigin.y + side * .14f)
                    for (index in 3 downTo 0) {
                        val x = faceOrigin.x + index * .25f * side
                        quadraticTo(x + .125f * side, faceOrigin.y + side * .25f, x, faceOrigin.y + side * .14f)
                    }
                    close()
                }
            } else null
            val brassGears = if (skin == DiceSkin.Brass) {
                listOf(Offset(.20f, .22f) to .20f, Offset(.73f, .68f) to .23f, Offset(.72f, .20f) to .13f)
                    .map { (position, size) ->
                        val gearCenter = faceOrigin + position * side
                        val radius = size * side
                        val gear = Path().apply {
                            for (index in 0 until 48) {
                                val angle = index * 2 * PI / 48
                                val toothRadius = if (index % 4 in 1..2) radius else radius * .8f
                                val point = gearCenter + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * toothRadius
                                if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                            }
                            close()
                        }
                        Triple(gear, gearCenter, radius)
                    }
            } else emptyList()
            val pipColor = when (skin) {
                DiceSkin.Winter -> Color(0xFF17536B)
                DiceSkin.Starry -> Color(0xFFFFC656)
                DiceSkin.Iron -> Color(0xFF555C62)
                DiceSkin.Shine -> Color(0xFF6EB8D7)
                DiceSkin.Monster -> Color(0xFFFFC351)
                DiceSkin.Mystic -> Color(0xFF8CEA50)
                DiceSkin.Bone -> Color(0xFFF4E4C6)
                DiceSkin.Toy -> Color(0xFF1E2C55)
                DiceSkin.Love -> Color(0xFFC41638)
                DiceSkin.Flower -> Color(0xFFFFF3DD)
                DiceSkin.Mummy -> Color(0xFF321A19)
                DiceSkin.Luck -> Color(0xFF14684B)
                DiceSkin.Leopard -> Color(0xFF392318)
                else -> Color.Black
            }
            val diamondFacets = if (skin == DiceSkin.Shine) {
                Path().apply {
                    pipCenters.forEach { center ->
                        val top = center + diamondPoints[0] * pipRadius
                        val right = center + diamondPoints[1] * pipRadius
                        moveTo(top.x, top.y)
                        lineTo(right.x, right.y)
                        lineTo(center.x, center.y)
                        close()
                    }
                }
            } else {
                null
            }
            val holes = if (skin == DiceSkin.Rotten) {
                pipCenters.map { center ->
                    center to Brush.radialGradient(
                        0f to Color(0xFF050604),
                        .67f to Color(0xFF080A06),
                        .84f to Color(0xFF25281B),
                        1f to Color(0xFFA4A88A),
                        center = center - Offset(.06f, .1f) * pipRadius,
                        radius = pipRadius.coerceAtLeast(.01f),
                    )
                }
            } else {
                emptyList()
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
                if (lovePattern != null) {
                    clipPath(faceOutline) {
                        drawPath(lovePattern, Color(0x80FFEEF5), style = Stroke(side * .016f))
                    }
                }
                if (spiderWeb != null) {
                    clipPath(faceOutline) {
                        drawPath(spiderWeb, Color(0x994B4B48), style = Stroke(side * .009f))
                    }
                }
                if (brickJoints != null) {
                    clipPath(faceOutline) {
                        drawPath(brickJoints, Color(0xFFCEAD91), style = Stroke(side * .018f))
                    }
                }
                if (cakeIcing != null) {
                    clipPath(faceOutline) {
                        drawRect(Color(0x99D58C69), faceOrigin + Offset(0f, .72f) * side, Size(side, side * .065f))
                        drawPath(cakeIcing, Color(0xFFFFC7D3))
                        drawPath(cakeIcing, Color(0xFFD98DA1), style = Stroke(side * .012f))
                    }
                }
                if (brassGears.isNotEmpty()) {
                    clipPath(faceOutline) {
                        brassGears.forEach { (gear, gearCenter, radius) ->
                            drawPath(gear, Color(0xFF755024))
                            drawPath(gear, Color(0xFFEDC676), style = Stroke(side * .009f))
                            drawCircle(Color(0xFFBD8D42), radius * .68f, gearCenter)
                            drawCircle(Color(0xFF68431D), radius * .48f, gearCenter, style = Stroke(side * .012f))
                            drawCircle(Color(0xFF5A3919), radius * .14f, gearCenter)
                            for (index in 0 until 4) {
                                val angle = index * PI / 2
                                val direction = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                                drawLine(Color(0xFF68431D), gearCenter + direction * radius * .18f, gearCenter + direction * radius * .45f, side * .012f)
                            }
                        }
                    }
                }
                if (skin == DiceSkin.Space) {
                    clipPath(faceOutline) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0x665E48A8), Color.Transparent),
                                center = faceOrigin + Offset(.65f, .32f) * side,
                                radius = side * .65f,
                            ),
                            radius = side * .65f,
                            center = faceOrigin + Offset(.65f, .32f) * side,
                        )
                        spaceStars.forEachIndexed { index, star ->
                            drawCircle(
                                color = Color(0xDDE5F4FF),
                                radius = side * if (index % 4 == 0) .013f else .007f,
                                center = faceOrigin + star * side,
                            )
                        }
                    }
                }
                if (skin == DiceSkin.Glass) {
                    drawPath(faceOutline, Color(0xADE4F8FF), style = Stroke(side * .025f))
                    drawLine(
                        color = Color(0xDAFFFFFF),
                        start = faceOrigin + Offset(.21f, .14f) * side,
                        end = faceOrigin + Offset(.62f, .14f) * side,
                        strokeWidth = side * .026f,
                        cap = StrokeCap.Round,
                    )
                }
                if (skin == DiceSkin.Transparent) {
                    drawPath(faceOutline, Color(0x50E4F8FF), style = Stroke(side * .015f))
                }
                when (skin) {
                    DiceSkin.BuildingBlocks -> pipCenters.forEach { center ->
                        val pieceSize = Size(1.7f * pipRadius, 1.7f * pipRadius)
                        val topLeft = center - Offset(.85f, .85f) * pipRadius
                        drawRoundRect(
                            color = Color(0xFF8A5E05),
                            topLeft = topLeft + Offset(.08f, .13f) * pipRadius,
                            size = pieceSize,
                            cornerRadius = CornerRadius(pipRadius * .12f),
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(Color(0xFFFFE576), Color(0xFFF2B912)),
                                topLeft, topLeft + Offset(pieceSize.width, pieceSize.height)),
                            topLeft = topLeft,
                            size = pieceSize,
                            cornerRadius = CornerRadius(pipRadius * .12f),
                        )
                        drawCircle(Color(0xFFDA9D09), pipRadius * .49f, center + Offset(.04f, .07f) * pipRadius)
                        drawCircle(Color(0xFFFFE05C), pipRadius * .43f, center)
                        drawCircle(Color(0xFFFFF0A5), pipRadius * .16f, center - Offset(.13f, .13f) * pipRadius)
                    }
                    DiceSkin.Brass -> pipCenters.forEach { center ->
                        drawCircle(Color(0xFFE7C77F), pipRadius, center)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF31200F), Color(0xFF604019), Color(0xFF93662D)),
                                center = center - Offset(.16f, .18f) * pipRadius,
                                radius = pipRadius * .85f,
                            ),
                            radius = pipRadius * .8f,
                            center = center,
                        )
                    }
                    DiceSkin.Cake -> pipCenters.forEach { center ->
                        val stem = Path().apply {
                            moveTo(center.x, center.y - pipRadius * .5f)
                            quadraticTo(
                                center.x + pipRadius * .05f, center.y - pipRadius * 1.24f,
                                center.x + pipRadius * .48f, center.y - pipRadius * 1.36f,
                            )
                        }
                        drawPath(stem, Color(0xFF57743A), style = Stroke(pipRadius * .15f, cap = StrokeCap.Round))
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFF7781), Color(0xFFDB3047), Color(0xFF921B32)),
                                center = center - Offset(.25f, .24f) * pipRadius,
                                radius = pipRadius * 1.1f,
                            ),
                            radius = pipRadius * .75f,
                            center = center,
                        )
                        drawCircle(Color(0xFFFFDBDA), pipRadius * .13f, center - Offset(.25f, .26f) * pipRadius)
                    }
                    DiceSkin.Brick -> pipCenters.forEach { center ->
                        val holeSize = Size(1.7f * pipRadius, 1.25f * pipRadius)
                        val holeTopLeft = center - Offset(.85f, .625f) * pipRadius
                        drawRoundRect(
                            color = Color(0xFFDB9270),
                            topLeft = holeTopLeft,
                            size = holeSize,
                            cornerRadius = CornerRadius(pipRadius * .14f),
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF2D1814), Color(0xFF61291E)),
                                holeTopLeft,
                                holeTopLeft + Offset(holeSize.width, holeSize.height),
                            ),
                            topLeft = holeTopLeft + Offset(.1f, .1f) * pipRadius,
                            size = Size(holeSize.width - .2f * pipRadius, holeSize.height - .2f * pipRadius),
                            cornerRadius = CornerRadius(pipRadius * .08f),
                        )
                    }
                    DiceSkin.Space -> pipCenters.forEach { center ->
                        drawOval(
                            color = Color(0xFFC9BAED),
                            topLeft = center - Offset(1f, .32f) * pipRadius,
                            size = Size(2f * pipRadius, .64f * pipRadius),
                            style = Stroke(pipRadius * .16f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF9FF7F2), Color(0xFF2789B2), Color(0xFF154C85)),
                                center = center - Offset(.2f, .2f) * pipRadius,
                                radius = pipRadius * .72f,
                            ),
                            radius = pipRadius * .62f,
                            center = center,
                        )
                    }
                    DiceSkin.Spider -> pipCenters.forEach { center ->
                        val black = Color(0xFF151515)
                        for (direction in listOf(-1f, 1f)) {
                            for (leg in 0..3) {
                                val y = (leg - 1.5f) * .28f
                                val joint = center + Offset(direction * .52f, y - .12f) * pipRadius
                                val end = center + Offset(direction * .92f, y + .12f) * pipRadius
                                drawLine(black, center + Offset(direction * .15f, y * .35f) * pipRadius, joint, pipRadius * .12f, cap = StrokeCap.Round)
                                drawLine(black, joint, end, pipRadius * .12f, cap = StrokeCap.Round)
                            }
                        }
                        drawOval(black, center - Offset(.30f, .26f) * pipRadius, Size(.60f * pipRadius, .68f * pipRadius))
                        drawCircle(black, pipRadius * .22f, center - Offset(0f, .36f) * pipRadius)
                    }
                    DiceSkin.Rotten -> holes.forEach { (center, brush) ->
                        drawCircle(brush, radius = pipRadius, center = center)
                    }
                    DiceSkin.Monster -> pipCenters.forEach { center ->
                        drawCircle(Color(0xFF4D211D), radius = pipRadius, center = center)
                        drawCircle(pipColor, radius = pipRadius * .86f, center = center)
                        drawOval(
                            color = Color(0xFF210C19),
                            topLeft = center - Offset(.23f, .65f) * pipRadius,
                            size = Size(pipRadius * .46f, pipRadius * 1.3f),
                        )
                        drawCircle(
                            color = Color(0xFFFFF5D9),
                            radius = pipRadius * .16f,
                            center = center - Offset(.3f, .35f) * pipRadius,
                        )
                    }
                    DiceSkin.Fluffy -> pipCenters.forEach { center ->
                        drawCircle(Color(0xFF734A36), radius = pipRadius, center = center)
                        drawCircle(Color(0xFFFFEEDC), radius = pipRadius * .88f, center = center)
                        drawCircle(Color(0xFF422A24), radius = pipRadius * .73f, center = center)
                        drawCircle(Color(0xFF1D1720), radius = pipRadius * .56f, center = center)
                        drawCircle(
                            color = Color(0xFFFFFAEF),
                            radius = pipRadius * .2f,
                            center = center - Offset(.25f, .28f) * pipRadius,
                        )
                        drawCircle(
                            color = Color(0xFFFFDBBA),
                            radius = pipRadius * .10f,
                            center = center + Offset(.26f, .23f) * pipRadius,
                        )
                    }
                    DiceSkin.Plush -> pipCenters.forEach { center ->
                        drawCircle(Color(0xFF663443), radius = pipRadius, center = center)
                        drawCircle(Color(0xFFE8A0AB), radius = pipRadius * .88f, center = center)
                        drawCircle(Color(0xFFBB6D83), radius = pipRadius * .73f, center = center)
                        buttonHoleOffsets.forEach { offset ->
                            drawCircle(
                                color = Color(0xFF381F31),
                                radius = pipRadius * .16f,
                                center = center + offset * pipRadius,
                            )
                        }
                    }
                    DiceSkin.Bone -> {
                        val shadow = Color(0xFF493527)
                        drawPath(pips, pipColor)
                        drawPath(pips, shadow, style = Stroke(pipRadius * .12f))
                        pipCenters.forEach { center ->
                            drawOval(
                                color = shadow,
                                topLeft = center + Offset(-.11f, .11f) * pipRadius,
                                size = Size(pipRadius * .22f, pipRadius * .26f),
                            )
                            skullSides.forEach { direction ->
                                drawCircle(
                                    color = shadow,
                                    radius = pipRadius * .22f,
                                    center = center + Offset(direction * .34f, -.19f) * pipRadius,
                                )
                                drawLine(
                                    color = shadow,
                                    start = center + Offset(direction * .16f, .65f) * pipRadius,
                                    end = center + Offset(direction * .16f, .91f) * pipRadius,
                                    strokeWidth = pipRadius * .095f,
                                )
                            }
                        }
                    }
                    DiceSkin.Flower -> {
                        drawPath(pips, pipColor)
                        pipCenters.forEach { center ->
                            drawCircle(Color(0xFFF5AB34), radius = pipRadius * .34f, center = center)
                            drawCircle(Color(0xFFFFDF7D), radius = pipRadius * .2f, center = center)
                        }
                    }
                    DiceSkin.Mummy -> {
                        drawPath(pips, pipColor)
                        clipPath(pips) {
                            pipCenters.forEach { center ->
                                drawCircle(Color(0xFFAF1925), radius = pipRadius * .45f, center = center)
                                drawCircle(Color(0xFFFF3D35), radius = pipRadius * .32f, center = center)
                                drawOval(
                                    color = Color(0xFF4B1119),
                                    topLeft = center - Offset(.105f, .24f) * pipRadius,
                                    size = Size(.21f * pipRadius, .48f * pipRadius),
                                )
                                drawCircle(
                                    color = Color(0xFFFFBEA1),
                                    radius = pipRadius * .085f,
                                    center = center - Offset(.16f, .16f) * pipRadius,
                                )
                            }
                        }
                        drawPath(pips, Color(0xFFDCC49F), style = Stroke(pipRadius * .13f))
                    }
                    else -> drawPath(pips, pipColor)
                }
                if (skin == DiceSkin.Iron) {
                    drawPath(pips, Color(0xFF30353A), style = Stroke(side * .016f))
                }
                if (diamondFacets != null) {
                    drawPath(diamondFacets, Color(0xFFF3FAFF))
                }
            }
        },
    )
}

private fun Path.addHeart(center: Offset, radius: Float) {
    val (x, y) = center
    moveTo(x, y - .48f * radius)
    cubicTo(
        x - .55f * radius, y - 1.23f * radius,
        x - 1.23f * radius, y - .8f * radius,
        x - radius, y - .19f * radius,
    )
    cubicTo(
        x - .83f * radius, y + .25f * radius,
        x - .29f * radius, y + .69f * radius,
        x, y + .94f * radius,
    )
    cubicTo(
        x + .29f * radius, y + .69f * radius,
        x + .83f * radius, y + .25f * radius,
        x + radius, y - .19f * radius,
    )
    cubicTo(
        x + 1.23f * radius, y - .8f * radius,
        x + .55f * radius, y - 1.23f * radius,
        x, y - .48f * radius,
    )
    close()
}

private fun Path.addClover(center: Offset, radius: Float) {
    val (x, y) = center
    moveTo(x, y - .3f * radius)
    cubicTo(
        x + .42f * radius, y - 1.2f * radius,
        x + 1.3f * radius, y - .82f * radius,
        x + .93f * radius, y - .31f * radius,
    )
    quadraticTo(x + .72f * radius, y - .02f * radius, x + .28f * radius, y - .02f * radius)
    cubicTo(
        x + 1.19f * radius, y - .08f * radius,
        x + 1.17f * radius, y + .88f * radius,
        x + .6f * radius, y + .75f * radius,
    )
    quadraticTo(x + .3f * radius, y + .69f * radius, x + .04f * radius, y + .26f * radius)
    quadraticTo(x - .04f * radius, y + .77f * radius, x - .5f * radius, y + .99f * radius)
    lineTo(x - .62f * radius, y + .82f * radius)
    quadraticTo(x - .28f * radius, y + .65f * radius, x - .19f * radius, y + .25f * radius)
    cubicTo(
        x - .6f * radius, y + 1.02f * radius,
        x - 1.32f * radius, y + .67f * radius,
        x - .91f * radius, y + .16f * radius,
    )
    quadraticTo(x - .72f * radius, y - .09f * radius, x - .31f * radius, y - .03f * radius)
    cubicTo(
        x - 1.22f * radius, y - .15f * radius,
        x - 1.22f * radius, y - 1.03f * radius,
        x - .61f * radius, y - .89f * radius,
    )
    quadraticTo(x - .27f * radius, y - .84f * radius, x, y - .3f * radius)
    close()
}
