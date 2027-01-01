package com.debrit.tv.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.ui.components.CatalogRow
import com.debrit.tv.ui.components.HeroBanner

private data class NavEntry(
    val section: DebrITSection,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DebrITHomeScreen(
    uiState: HomeUiState,
    onSelectSection: (DebrITSection) -> Unit,
    onPlayClick: (MetaPreview) -> Unit,
    onDetailsClick: (MetaPreview) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navEntries = remember {
        listOf(
            NavEntry(DebrITSection.HOME, "Inicio", Icons.Rounded.Home),
            NavEntry(DebrITSection.MOVIES, "Películas", Icons.Rounded.Movie),
            NavEntry(DebrITSection.SERIES, "Series", Icons.Rounded.Tv),
            NavEntry(DebrITSection.KIDS, "Infantil", Icons.Rounded.ChildCare),
            NavEntry(DebrITSection.MUSIC, "Música", Icons.Rounded.LibraryMusic)
        )
    }

    val fallbackHero = remember {
        MetaPreview(
            id = "preview-dune-2",
            type = "movie",
            name = "Dune: Parte Dos",
            releaseInfo = "2024",
            description = "Paul Atreides se une a los Fremen para emprender una guerra de venganza contra los conspiradores que destruyeron a su familia."
        )
    }

    val firstShelfItem = uiState.shelves.firstOrNull()?.items?.firstOrNull()
    var featuredItem by remember(uiState.selectedSection, firstShelfItem?.id) {
        mutableStateOf(uiState.featuredItem ?: firstShelfItem ?: fallbackHero)
    }

    LaunchedEffect(uiState.featuredItem, firstShelfItem) {
        if (uiState.featuredItem != null) {
            featuredItem = uiState.featuredItem
        } else if (firstShelfItem != null && featuredItem.id == fallbackHero.id) {
            featuredItem = firstShelfItem
        }
    }

    var railExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 76.dp),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item(key = "hero_banner") {
                featuredItem?.let { hero ->
                    HeroBanner(
                        item = hero,
                        onPlayClick = onPlayClick,
                        onDetailsClick = onDetailsClick
                    )
                }
            }

            if (uiState.shelves.isNotEmpty()) {
                items(
                    items = uiState.shelves,
                    key = { it.id }
                ) { shelf ->
                    CatalogRow(
                        title = shelf.title,
                        items = shelf.items,
                        onItemClick = onDetailsClick,
                        onItemFocused = { focused -> featuredItem = focused }
                    )
                }
            } else {
                item(key = "preview_shelf") {
                    val previewItems = remember {
                        listOf(
                            fallbackHero,
                            MetaPreview(
                                id = "preview-interstellar",
                                type = "movie",
                                name = "Interstellar",
                                releaseInfo = "2014"
                            ),
                            MetaPreview(
                                id = "preview-blade-runner",
                                type = "movie",
                                name = "Blade Runner 2049",
                                releaseInfo = "2017"
                            ),
                            MetaPreview(
                                id = "preview-severance",
                                type = "series",
                                name = "Severance",
                                releaseInfo = "2022"
                            )
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CatalogRow(
                            title = "Vista previa",
                            items = previewItems,
                            onItemClick = onDetailsClick,
                            onItemFocused = { focused -> featuredItem = focused }
                        )
                        Text(
                            text = uiState.statusMessage
                                ?: "Mostrando vista previa. Añade tus addons JSON o vincula Trakt en Ajustes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF9AA5B8),
                            modifier = Modifier.padding(horizontal = 28.dp)
                        )
                    }
                }
            }
        }

        // Rail lateral estrecho y flotante estilo cine
        CinemaSideRail(
            entries = navEntries,
            selectedSection = uiState.selectedSection,
            expanded = railExpanded,
            onExpandChange = { railExpanded = it },
            onSelectSection = onSelectSection,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CinemaSideRail(
    entries: List<NavEntry>,
    selectedSection: DebrITSection,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSelectSection: (DebrITSection) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val railWidth = if (expanded) 210.dp else 72.dp

    Column(
        modifier = modifier
            .animateContentSize()
            .width(railWidth)
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0xE6090B10),
                    0.78f to Color(0xB3090B10),
                    1.0f to Color.Transparent
                )
            )
            .padding(vertical = 18.dp, horizontal = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (expanded) "DebrIT" else "D",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5F7FA),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            RailActionRow(
                icon = Icons.Rounded.Search,
                label = "Buscar",
                selected = false,
                expanded = expanded,
                onExpandChange = onExpandChange,
                onClick = onOpenSearch
            )

            Spacer(modifier = Modifier.height(6.dp))

            entries.forEach { entry ->
                RailActionRow(
                    icon = entry.icon,
                    label = entry.label,
                    selected = entry.section == selectedSection,
                    expanded = expanded,
                    onExpandChange = onExpandChange,
                    onClick = { onSelectSection(entry.section) }
                )
            }
        }

        RailActionRow(
            icon = Icons.Rounded.Settings,
            label = "Ajustes",
            selected = false,
            expanded = expanded,
            onExpandChange = onExpandChange,
            onClick = onOpenSettings
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RailActionRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    LaunchedEffect(isFocused) {
        if (isFocused) onExpandChange(true)
    }

    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        isFocused -> Color(0x33FFFFFF)
        selected -> Color(0x1FFFFFFF)
        else -> Color.Transparent
    }
    val contentColor = when {
        isFocused -> Color.White
        selected -> Color(0xFFF5F7FA)
        else -> Color(0xFF9AA5B8)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .then(
                if (isFocused) {
                    Modifier.border(1.dp, Color(0x88FFFFFF), shape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        if (expanded) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected || isFocused) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}