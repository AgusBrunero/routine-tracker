package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.components.ActionTooltip
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.core.ui.bannerCatalog
import com.agusbrunero.routinetracker.core.ui.iconCatalog
import com.agusbrunero.routinetracker.ui.theme.BannerColors
import com.agusbrunero.routinetracker.ui.theme.OnBluePrimary
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

@Composable
internal fun RoutineHeader(
    banner: RoutineBanner,
    photo: ImageBitmap?,
    icon: RoutineIcon?,
    onBannerClick: () -> Unit,
    onIconClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bannerLabel = stringResource(R.string.appearance_banner)
    val iconLabel = stringResource(R.string.appearance_icon)
    val currentBanner = stringResource(bannerCatalog.getValue(banner).label)
    val choice = icon?.let { iconCatalog.getValue(it) }
    val currentIcon = choice?.let { stringResource(it.label) }
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.fillMaxWidth().wrapContentWidth().widthIn(max = Dimensions.bannerMaxWidth),
        contentAlignment = Alignment.BottomCenter
    ) {
        ActionTooltip(bannerLabel, Modifier.padding(bottom = Dimensions.bannerIconDiameter / 2)) {
            Box(
                Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable(role = Role.Button, onClick = onBannerClick)
                    .semantics {
                        contentDescription = bannerLabel
                        stateDescription = currentBanner
                    }
            ) {
                BannerArtwork(banner, photo)
                Icon(
                    Icons.Default.Edit, null,
                    Modifier.align(Alignment.TopEnd).padding(Dimensions.compact)
                        .background(colors.scrim.copy(alpha = 0.45f), CircleShape)
                        .padding(Dimensions.small).size(Dimensions.compactIcon),
                    tint = OnBluePrimary
                )
            }
        }
        ActionTooltip(iconLabel) {
            Box(
                Modifier.size(Dimensions.bannerIconDiameter)
                    .background(colors.background, CircleShape).padding(Dimensions.bannerIconRing)
                    .clip(CircleShape).background(colors.primaryContainer)
                    .clickable(role = Role.Button, onClick = onIconClick)
                    .semantics {
                        contentDescription = iconLabel
                        if (currentIcon != null) stateDescription = currentIcon
                    },
                contentAlignment = Alignment.Center
            ) {
                val glyph = Modifier.size(Dimensions.bannerIconGlyph)
                if (choice == null) {
                    Icon(Icons.Default.Add, null, glyph, tint = colors.onPrimaryContainer)
                } else {
                    Icon(painterResource(choice.drawable), null, glyph, tint = colors.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
internal fun BannerArtwork(banner: RoutineBanner, photo: ImageBitmap?) {
    val choice = bannerCatalog.getValue(banner)
    Box(Modifier.fillMaxWidth().aspectRatio(BannerCrop.ASPECT.toFloat())
        .background(choice.color ?: BannerColors.Blue)) {
        when {
            choice.artwork != null -> Image(
                painterResource(choice.artwork), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop
            )
            banner == RoutineBanner.PHOTO && photo != null -> Image(
                photo, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop
            )
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RoutineHeaderPreview() {
    RoutineTrackerTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RoutineHeader(RoutineBanner.PARK_RIDE, null, RoutineIcon.BIKE, {}, {}, Modifier.padding(Dimensions.medium))
        }
    }
}
