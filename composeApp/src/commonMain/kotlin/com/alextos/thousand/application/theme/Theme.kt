package com.alextos.thousand.application.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import org.jetbrains.compose.resources.Font
import thousand.composeapp.generated.resources.Res
import thousand.composeapp.generated.resources.rubik_regular

private val DarkColorScheme = darkColorScheme(
    primary = AppColors.Accent,
    onPrimary = AppColors.OnAccent,
    primaryContainer = AppColors.SurfaceRaised,
    onPrimaryContainer = AppColors.TextPrimary,
    secondary = AppColors.Positive,
    onSecondary = AppColors.OnAccent,
    secondaryContainer = AppColors.SurfaceRaised,
    onSecondaryContainer = AppColors.TextPrimary,
    tertiary = AppColors.Highlight,
    onTertiary = AppColors.OnAccent,
    tertiaryContainer = AppColors.SurfaceRaised,
    onTertiaryContainer = AppColors.TextPrimary,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Background,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceMuted,
    onSurfaceVariant = AppColors.TextSecondary,
    surfaceDim = AppColors.Background,
    surfaceBright = AppColors.SurfaceRaised,
    surfaceContainerLowest = AppColors.Background,
    surfaceContainerLow = AppColors.Sheet,
    surfaceContainer = AppColors.SurfaceInset,
    surfaceContainerHigh = AppColors.SurfaceRaised,
    surfaceContainerHighest = AppColors.SurfaceMuted,
    outline = AppColors.Outline,
    outlineVariant = AppColors.OutlineSubtle,
    error = AppColors.Danger,
    onError = AppColors.OnAccent,
)

@Composable
fun ThousandTheme(
    content: @Composable () -> Unit,
) {
    val fontFamily = FontFamily(Font(Res.font.rubik_regular))
    val defaultTypography = Typography()
    val typography = Typography(
        displayLarge = defaultTypography.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = defaultTypography.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = defaultTypography.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = defaultTypography.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = defaultTypography.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = defaultTypography.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = defaultTypography.labelSmall.copy(fontFamily = fontFamily),
    )
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = typography,
        shapes = androidx.compose.material3.Shapes(
            extraSmall = AppShapes.Inset,
            small = AppShapes.Row,
            medium = AppShapes.Row,
            large = AppShapes.Panel,
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(AppDimens.SheetRadius),
        ),
        content = content,
    )
}
