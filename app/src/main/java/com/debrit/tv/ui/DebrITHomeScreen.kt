package com.debrit.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.data.ResolvedStreamCandidate
import com.debrit.tv.ui.components.CatalogRow
import com.debrit.tv.ui.components.HeroBanner
import com.debrit.tv.ui.details.DebrITDetailsScreen
import com.debrit.tv.ui.details.DetailsViewModel
import com.debrit.tv.ui.settings.DebrITSettingsScreen
import com.debrit.tv.ui.settings.SettingsViewModel

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DebrITHomeScreen(
    homeViewModel: HomeViewModel,
    settingsViewModel: SettingsViewModel,
    detailsViewModel: DetailsViewModel,
    onPlayItem: (MetaPreview) -> Unit,
    onPlayResolvedStream: (MetaPreview, ResolvedStreamCandidate) -> Unit
) {
    var selectedSection by remember { mutableStateOf(DebrITSection.HOME) }
    var activeDetailsItem by remember { mutableStateOf<MetaPreview?>(null) }
    var focusedHeroItem by remember(selectedSection) { mutableStateOf(homeViewModel.featuredItem) }

    LaunchedEffect(selectedSection) {
        activeDetailsItem = null
        homeViewModel.loadSection(selectedSection)
    }

    LaunchedEffect(homeViewModel.featuredItem) {
        if (focusedHeroItem == null || selectedSection != DebrITSection.HOME) {
            focusedHeroItem = homeViewModel.featuredItem
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        val currentDetails = activeDetailsItem
        if (currentDetails != null) {
            DebrITDetailsScreen(
                item = currentDetails,
                viewModel = detailsViewModel,
                onBack = {
                    detailsViewModel.clear()
                    activeDetailsItem = null
                },
                onPlayStream = { meta, stream ->
                    onPlayResolvedStream(meta, stream)
                }
            )
            return@Surface
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E1015))
        ) {
            NavigationRailSidebar(
                selectedSection = selectedSection,
                onSelectSection = { selectedSection = it }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                when (selectedSection) {
                    DebrITSection.SETTINGS -> DebrITSettingsScreen(viewModel = settingsViewModel)
                    DebrITSection.SEARCH -> PlaceholderSectionPage(
                        title = "Buscar",
                        subtitle = "Búsqueda unificada sobre tus catálogos JSON y TMDb."
                    )
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            item(key = "hero_${selectedSection.route}", contentType = "hero") {
                                HeroBanner(
                                    item = focusedHeroItem ?: homeViewModel.featuredItem,
                                    onPlayClick = onPlayItem,
                                    onDetailsClick = { activeDetailsItem = it }
                                )
                            }

                            homeViewModel.statusMessage?.let { msg ->
                                item(key = "status_${selectedSection.route}") {
                                    Text(
                                        text = msg,
                                        color = Color(0xFF8AA4D6),
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 32.dp)
                                    )
                                }
                            }

                            items(
                                items = homeViewModel.shelves,
                                key = { "${selectedSection.route}_${it.id}" },
                                contentType = { "catalog_row" }
                            ) { shelf ->
                                CatalogRow(
                                    shelf = shelf,
                                    onItemFocused = { focusedHeroItem = it },
                                    onItemClick = { activeDetailsItem = it }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NavigationRailSidebar(
    selectedSection: DebrITSection,
    onSelectSection: (DebrITSection) -> Unit
) {
    Column(
        modifier = Modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(Color(0xFF131720))
            .padding(horizontal = 12.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "DebrIT",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 10.dp, bottom = 14.dp)
        )

        DebrITSection.entries.forEach { section ->
            val isSelected = section == selectedSection
            Button(
                onClick = { onSelectSection(section) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = section.icon(),
                        contentDescription = section.title
                    )
                    Text(
                        text = section.title,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaceholderSectionPage(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            color = Color(0xFFB0B7C3),
            fontSize = 16.sp,
            lineHeight = 24.sp
        )
    }
}

private fun DebrITSection.icon(): ImageVector = when (this) {
    DebrITSection.HOME -> Icons.Rounded.Home
    DebrITSection.MOVIES -> Icons.Rounded.Movie
    DebrITSection.SERIES -> Icons.Rounded.Tv
    DebrITSection.KIDS -> Icons.Rounded.ChildCare
    DebrITSection.MUSIC -> Icons.Rounded.MusicNote
    DebrITSection.DOCS -> Icons.Rounded.MenuBook
    DebrITSection.SEARCH -> Icons.Rounded.Search
    DebrITSection.SETTINGS -> Icons.Rounded.Settings
}