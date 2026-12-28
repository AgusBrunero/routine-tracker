package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.RoutineBanner
import com.agusbrunero.routinetracker.core.model.RoutineIcon
import com.agusbrunero.routinetracker.core.ui.*
import com.agusbrunero.routinetracker.ui.theme.OnBluePrimary
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

internal enum class Picker { BANNER, ICON }

private enum class BannerTab(val title: Int) {
    COLOR(R.string.appearance_color), ART(R.string.appearance_art), GALLERY(R.string.appearance_gallery)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearancePicker(
    picker: Picker,
    banner: RoutineBanner,
    icon: RoutineIcon?,
    photo: ImageBitmap?,
    onBack: () -> Unit,
    onBanner: (RoutineBanner) -> Unit,
    onIcon: (RoutineIcon?) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable {
        mutableStateOf(when {
            banner == RoutineBanner.PHOTO -> BannerTab.GALLERY
            bannerCatalog.getValue(banner).artwork != null -> BannerTab.ART
            else -> BannerTab.COLOR
        })
    }
    val terms = remember(query) { searchTerms(query) }
    val icons = picker == Picker.ICON
    val title = if (icons) R.string.appearance_icon else R.string.appearance_banner
    val hint = if (icons) R.string.appearance_search_icon else R.string.appearance_search_banner
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_cancel))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(hint)) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, stringResource(R.string.appearance_clear))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().padding(horizontal = Dimensions.medium)
            )
            if (icons) {
                IconGrid(terms, icon, onIcon)
            } else {
                Column(
                    Modifier.fillMaxSize().navigateOnHorizontalSwipe(
                        onNext = { BannerTab.entries.getOrNull(tab.ordinal + 1)?.let { tab = it } },
                        onPrevious = { BannerTab.entries.getOrNull(tab.ordinal - 1)?.let { tab = it } }
                    )
                ) {
                    TabRow(selectedTabIndex = tab.ordinal, containerColor = MaterialTheme.colorScheme.background) {
                        BannerTab.entries.forEach { page ->
                            Tab(selected = tab == page, onClick = { tab = page },
                                text = { Text(stringResource(page.title)) })
                        }
                    }
                    BannerOptions(tab, terms, banner, photo, onBanner, onPickPhoto)
                }
            }
        }
    }
}

@Composable
private fun IconGrid(terms: List<String>, icon: RoutineIcon?, onIcon: (RoutineIcon?) -> Unit) {
    val choices = remember(terms) { iconCatalog.values.filter { it.keywords.matchesAll(terms) } }
    if (choices.isEmpty()) return EmptyResults()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (icon != null && terms.isEmpty()) {
            TextButton(onClick = { onIcon(null) }) { Text(stringResource(R.string.appearance_remove_icon)) }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(Dimensions.bannerGridCell),
            contentPadding = PaddingValues(Dimensions.medium),
            verticalArrangement = Arrangement.spacedBy(Dimensions.medium)
        ) {
            items(choices, key = { it.icon }) { choice ->
                val active = choice.icon == icon
                val colors = MaterialTheme.colorScheme
                ChoiceTile(stringResource(choice.label), active, { onIcon(choice.icon) }, CircleShape) {
                    Icon(painterResource(choice.drawable), null,
                        Modifier.size(Dimensions.bannerSwatch)
                            .background(if (active) colors.primary else colors.surfaceContainerHigh, CircleShape)
                            .padding(Dimensions.medium),
                        tint = if (active) colors.onPrimary else colors.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun BannerOptions(
    tab: BannerTab,
    terms: List<String>,
    banner: RoutineBanner,
    photo: ImageBitmap?,
    onBanner: (RoutineBanner) -> Unit,
    onPickPhoto: () -> Unit
) {
    val choices = remember(tab, terms) {
        bannerCatalog.values.filter { choice ->
            choice.keywords.matchesAll(terms) && when (tab) {
                BannerTab.COLOR -> choice.color != null
                BannerTab.ART -> choice.artwork != null
                BannerTab.GALLERY -> choice.banner == RoutineBanner.PHOTO
            }
        }
    }
    if (choices.isEmpty()) return EmptyResults()
    if (tab == BannerTab.GALLERY) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Dimensions.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimensions.medium)
        ) {
            Button(onClick = onPickPhoto) {
                Icon(painterResource(R.drawable.ic_photo_library), null)
                Spacer(Modifier.width(Dimensions.small))
                Text(stringResource(R.string.appearance_pick))
            }
            Text(stringResource(R.string.appearance_gallery_info), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (photo != null) {
                ChoiceTile(stringResource(R.string.appearance_photo), banner == RoutineBanner.PHOTO,
                    { onBanner(RoutineBanner.PHOTO) }) { BannerArtwork(RoutineBanner.PHOTO, photo) }
            }
        }
        return
    }
    val solid = tab == BannerTab.COLOR
    LazyVerticalGrid(
        columns = if (solid) GridCells.Adaptive(Dimensions.bannerGridCell) else GridCells.Fixed(1),
        contentPadding = PaddingValues(Dimensions.medium),
        verticalArrangement = Arrangement.spacedBy(Dimensions.medium)
    ) {
        items(choices, key = { it.banner }) { choice ->
            val active = choice.banner == banner
            ChoiceTile(stringResource(choice.label), active, { onBanner(choice.banner) }) {
                if (choice.color != null) {
                    Box(Modifier.size(Dimensions.bannerSwatch).background(choice.color, MaterialTheme.shapes.large),
                        contentAlignment = Alignment.Center) {
                        if (active) {
                            Icon(Icons.Default.Check, null, Modifier
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f), CircleShape)
                                .padding(Dimensions.extraSmall), tint = OnBluePrimary)
                        }
                    }
                } else {
                    BannerArtwork(choice.banner, null)
                }
            }
        }
    }
}

@Composable
private fun ChoiceTile(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    shape: Shape = MaterialTheme.shapes.large,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = active }.padding(Dimensions.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimensions.small)
    ) {
        Box(Modifier.clip(shape).then(
            if (active) Modifier.border(Dimensions.selectionBorder, colors.primary, shape) else Modifier
        )) { content() }
        Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            color = if (active) colors.primary else colors.onSurface)
    }
}

@Composable
private fun EmptyResults() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.appearance_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun BannerPickerPreview() {
    RoutineTrackerTheme {
        AppearancePicker(Picker.BANNER, RoutineBanner.BLUE, null, null, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun IconPickerPreview() {
    RoutineTrackerTheme {
        AppearancePicker(Picker.ICON, RoutineBanner.BLUE, RoutineIcon.BIKE, null, {}, {}, {}, {})
    }
}
