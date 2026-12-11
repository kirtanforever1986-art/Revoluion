package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.cache.PhotoSaver

@Composable
fun CoverArtwork(
    coverUri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    contentScale: ContentScale = ContentScale.Crop,
    transparentBackground: Boolean = false,
    originalSize: Boolean = false,
    preserveAspectRatio: Boolean = false,
    showAdminEditOverlay: Boolean = false,
    onAdminEditClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDrawable = coverUri.startsWith("drawable://")
    val drawableId = remember(coverUri) {
        if (isDrawable) PhotoSaver.resolveDrawableId(coverUri) else 0
    }
    val useCoilForDrawable = isDrawable && drawableId == R.drawable.app_icon_portrait
    val imageModel = remember(coverUri, drawableId, useCoilForDrawable, originalSize, context) {
        when {
            useCoilForDrawable -> ImageRequest.Builder(context)
                .data(drawableId)
                .apply {
                    if (originalSize) size(coil.size.Size.ORIGINAL)
                }
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
            !isDrawable -> ImageRequest.Builder(context)
                .data(coverUri)
                .apply {
                    if (originalSize) size(coil.size.Size.ORIGINAL)
                }
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(120)
                .build()
            else -> null
        }
    }

    val containerBg = if (transparentBackground) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val effectiveScale = if (preserveAspectRatio) ContentScale.FillWidth else contentScale
    val childModifier = if (preserveAspectRatio) Modifier.fillMaxWidth() else Modifier.fillMaxSize()

    Box(
        modifier = modifier
            .clip(shape)
            .background(containerBg)
    ) {
        if (isDrawable && !useCoilForDrawable) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = contentDescription,
                contentScale = effectiveScale,
                modifier = childModifier
            )
        } else {
            AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = effectiveScale,
                modifier = childModifier
            )
        }

        if (showAdminEditOverlay && onAdminEditClick != null) {
            IconButton(
                onClick = onAdminEditClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit cover",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
