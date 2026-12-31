package com.cloudgaminghub.app.core.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.toBitmap
import com.cloudgaminghub.app.core.data.artwork.ArtworkLogoFilter

/**
 * Cloud-only artwork loader via Coil 3 with strict rejection of generic platform logos
 * (NVIDIA, GeForce, Xbox logo, placeholders) and rich gradient fallback cards.
 */
@Composable
fun GameArtworkImage(
    url: String,
    title: String,
    accentColorHex: Long,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.TopCenter,
    modifier: Modifier = Modifier,
    showFallbackTitle: Boolean = true,
    onDominantColorExtracted: ((Color) -> Unit)? = null,
) {
    val context = LocalContext.current
    val accentColor = remember(accentColorHex) { Color(accentColorHex) }
    val safeUrl = remember(url) {
        if (ArtworkLogoFilter.isValidGameArtwork(url)) url else ""
    }

    if (safeUrl.isBlank()) {
        LaunchedEffect(accentColor, title) { onDominantColorExtracted?.invoke(accentColor) }
        StyledFallbackPoster(title, accentColor, showFallbackTitle, modifier)
        return
    }

    val request = remember(safeUrl) {
        ImageRequest.Builder(context)
            .data(safeUrl)
            .crossfade(220)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = title,
        contentScale = contentScale,
        alignment = alignment,
        modifier = modifier,
        onSuccess = { state ->
            if (onDominantColorExtracted != null) {
                val image = state.result.image
                val bmp = runCatching {
                    image.toBitmap().let { raw ->
                        if (raw.config == Bitmap.Config.HARDWARE) {
                            raw.copy(Bitmap.Config.ARGB_8888, false)
                        } else {
                            raw
                        }
                    }
                }.getOrNull()
                if (bmp != null) {
                    runCatching {
                        val palette = Palette.from(bmp).maximumColorCount(12).generate()
                        val rgb = palette.getVibrantColor(
                            palette.getDominantColor(accentColorHex.toInt()),
                        )
                        onDominantColorExtracted(Color(rgb))
                    }
                }
            }
        },
        loading = {
            StyledFallbackPoster(title, accentColor, showFallbackTitle, Modifier.fillMaxSize())
        },
        error = {
            StyledFallbackPoster(title, accentColor, showFallbackTitle, Modifier.fillMaxSize())
        },
    )
}

@Composable
private fun StyledFallbackPoster(
    title: String,
    accentColor: Color,
    showTitle: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.72f),
                    Color(0xFF151926),
                    Color(0xFF0A0C12),
                ),
            ),
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (showTitle) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title.uppercase(),
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
