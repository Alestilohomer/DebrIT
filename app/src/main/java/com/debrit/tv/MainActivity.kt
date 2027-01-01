package com.debrit.tv

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.debrit.tv.core.model.DebrITSection
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.player.PlayerActivity
import com.debrit.tv.ui.DebrITHomeScreen
import com.debrit.tv.ui.HomeViewModel
import com.debrit.tv.ui.details.DebrITDetailsScreen
import com.debrit.tv.ui.details.DetailsViewModel
import com.debrit.tv.ui.search.DebrITSearchScreen
import com.debrit.tv.ui.search.SearchViewModel
import com.debrit.tv.ui.settings.DebrITSettingsScreen
import com.debrit.tv.ui.settings.SettingsViewModel

private enum class AppRoute {
    HOME,
    DETAILS,
    SEARCH,
    SETTINGS
}

private const val EXTRA_STREAM_URL = "stream_url"
private const val EXTRA_TITLE = "title"
private const val EXTRA_STREAM_LABEL = "stream_label"

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalTvMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val appContext = applicationContext
        val homeViewModel = HomeViewModel(appContext)

        setContent {
            val tvDarkScheme = remember {
                darkColorScheme(
                    primary = Color(0xFFF5F7FA),
                    onPrimary = Color(0xFF090B10),
                    secondary = Color(0xFF8FA3C8),
                    onSecondary = Color(0xFF090B10),
                    background = Color(0xFF090B10),
                    onBackground = Color(0xFFF5F7FA),
                    surface = Color(0xFF0E121B),
                    onSurface = Color(0xFFF5F7FA),
                    surfaceVariant = Color(0xFF181E2B),
                    onSurfaceVariant = Color(0xFFC7CEDB)
                )
            }

            val detailsViewModel = remember { DetailsViewModel(appContext) }
            val searchViewModel = remember { SearchViewModel(appContext) }
            val settingsViewModel = remember { SettingsViewModel(appContext) }

            var currentSection by remember { mutableStateOf(DebrITSection.HOME) }
            var currentRoute by remember { mutableStateOf(AppRoute.HOME) }
            var selectedItem by remember { mutableStateOf<MetaPreview?>(null) }

            LaunchedEffect(currentSection) {
                homeViewModel.loadSection(currentSection)
            }

            val returnToHome: () -> Unit = {
                currentRoute = AppRoute.HOME
                if (currentSection == DebrITSection.SETTINGS || currentSection == DebrITSection.SEARCH) {
                    currentSection = DebrITSection.HOME
                }
                homeViewModel.loadSection(currentSection)
            }

            BackHandler(enabled = currentRoute != AppRoute.HOME) {
                returnToHome()
            }

            val launchPlayer: (MetaPreview, String, String) -> Unit = { item, url, label ->
                val intent = Intent(this, PlayerActivity::class.java).apply {
                    putExtra(EXTRA_STREAM_URL, url)
                    putExtra(EXTRA_TITLE, item.name)
                    putExtra(EXTRA_STREAM_LABEL, label)
                }
                startActivity(intent)
            }

            val playItem: (MetaPreview) -> Unit = { item ->
                homeViewModel.resolveAndPlay(
                    item = item,
                    onStreamReady = { meta, candidate ->
                        launchPlayer(meta, candidate.directUrl, candidate.label)
                    },
                    onError = { msg ->
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }

            MaterialTheme(colorScheme = tvDarkScheme) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF090B10))
                ) {
                    when (currentRoute) {
                        AppRoute.HOME -> {
                            DebrITHomeScreen(
                                selectedSection = currentSection,
                                shelves = homeViewModel.shelves,
                                featuredItem = homeViewModel.featuredItem,
                                statusMessage = homeViewModel.statusMessage,
                                isLoading = homeViewModel.isLoading,
                                onSelectSection = { section ->
                                    currentSection = section
                                    currentRoute = AppRoute.HOME
                                },
                                onPlayClick = playItem,
                                onDetailsClick = { item ->
                                    selectedItem = item
                                    currentRoute = AppRoute.DETAILS
                                },
                                onOpenSearch = { currentRoute = AppRoute.SEARCH },
                                onOpenSettings = { currentRoute = AppRoute.SETTINGS }
                            )
                        }

                        AppRoute.DETAILS -> {
                            selectedItem?.let { item ->
                                DebrITDetailsScreen(
                                    item = item,
                                    viewModel = detailsViewModel,
                                    onBack = returnToHome,
                                    onPlayStream = { meta, candidate ->
                                        launchPlayer(meta, candidate.directUrl, candidate.label)
                                    }
                                )
                            } ?: run { currentRoute = AppRoute.HOME }
                        }

                        AppRoute.SEARCH -> {
                            DebrITSearchScreen(
                                viewModel = searchViewModel,
                                onOpenDetails = { item ->
                                    selectedItem = item
                                    currentRoute = AppRoute.DETAILS
                                },
                                onPlayDirect = playItem
                            )
                        }

                        AppRoute.SETTINGS -> {
                            DebrITSettingsScreen(
                                viewModel = settingsViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}