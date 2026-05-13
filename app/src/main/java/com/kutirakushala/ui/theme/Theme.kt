package com.kutirakushala.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ForestryColorScheme = darkColorScheme(
    primary             = Canopy,           // bright sage — buttons, FABs
    onPrimary           = Forest,           // deep forest text on sage
    primaryContainer    = ForestMid,        // mid-green containers
    onPrimaryContainer  = CreamText,

    secondary           = GoldenMoss,       // yellow-green accent
    onSecondary         = MossBackground,
    secondaryContainer  = Color(0xFF2A3D10),
    onSecondaryContainer = GoldenMoss,

    tertiary            = MintText,         // soft mint
    onTertiary          = Forest,
    tertiaryContainer   = Color(0xFF1A3B2A),
    onTertiaryContainer = MintText,

    background          = MossBackground,   // near-black forest
    onBackground        = CreamText,

    surface             = MossSurface,      // dark moss cards
    onSurface           = CreamText,
    surfaceVariant      = MossSurfaceVar,
    onSurfaceVariant    = MintText,

    outline             = ForestLight,
    error               = ErrorRed,
    onError             = White,
)

@Composable
fun KutiraKushalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ForestryColorScheme,
        typography  = AppTypography,
        content     = content
    )
}
