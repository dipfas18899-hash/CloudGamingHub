package com.cloudgaminghub.app.core.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImagePainter
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads remote SteamGridDB/IGDB/CDN artwork via Coil 3 or native Android app banner/icon
 * via PackageManager, falling back to a rich styled ambient poster when offline.
 */
@Composable
fun GameArtworkImage(
    url: String,
    title: String,
    accentColorHex: Long,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier,
    showFallbackTitle: Boolean = true,
    onDominantColorExtracted: ((Color) -> Unit)? = null,
) {
    val context = LocalContext.current
    val accentColor = remember(accentColorHex) { Color(accentColorHex) }

    when {
        url.startsWith("android-app-icon://") || url.startsWith("android-app-banner://") -> {
            val isBanner = url.startsWith("android-app-banner://")
            val pkg = url.substringAfter("://")
            var bitmap by remember(url) { mutableStateOf<Bitmap?>(null) }

            LaunchedEffect(url) {
                bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val pm = context.packageManager
                        val drawable: Drawable? = if (isBanner) {
                            pm.getApplicationBanner(pkg) ?: pm.getApplicationIcon(pkg)
                        } else {
                            pm.getApplicationIcon(pkg)
                        }
                        drawable?.toBitmap(
                            width = if (isBanner) 640 else 256,
                            height = if (isBanner) 360 else 256,
                        )
                    }.getOrNull()
                }
                bitmap?.let { bmp ->
                    if (onDominantColorExtracted != null) {
                        val color = extractPaletteColor(bmp, accentColor)
                        onDominantColorExtracted(color)
                    }
                }
            }

            if (bitmap != null) {
                Box(
                    modifier = modifier.background(
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.55f),
                                Color(0xFF10131C),
                            ),
                        ),
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = title,
                        contentScale = if (isBanner) ContentScale.Crop else ContentScale.Fit,
                        modifier = if (isBanner) Modifier.fillMaxSize() else Modifier.padding(24.dp).fillMaxSize(),
                    )
                }
            } else {
                StyledFallbackPoster(title, accentColor, showFallbackTitle, modifier)
            }
        }

        url.isBlank() -> {
            LaunchedEffect(accentColor) { onDominantColorExtracted?.invoke(accentColor) }
            StyledFallbackPoster(title, accentColor, showFallbackTitle, modifier)
        }

        else -> {
            val request = remember(url) {
                ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(250)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = title,
                contentScale = contentScale,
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
    }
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
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 14.sp,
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

private suspend fun extractPaletteColor(bitmap: Bitmap, fallback: Color): Color =
    withContext(Dispatchers.Default) {
        runCatching {
            val palette = Palette.from(bitmap).generate()
            val rgb = palette.getVibrantColor(
                palette.getDominantColor(0xFFFF6342.toInt()),
            )
            Color(rgb)
        }.getOrDefault(fallback)
    }
