package com.debrit.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.media3.common.util.UnstableApi
import com.debrit.tv.player.PlayerActivity
import com.debrit.tv.ui.DebrITHomeScreen
import com.debrit.tv.ui.HomeViewModel
import com.debrit.tv.ui.details.DetailsViewModel
import com.debrit.tv.ui.settings.SettingsViewModel

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val homeViewModel = remember { HomeViewModel(applicationContext) }
            val settingsViewModel = remember { SettingsViewModel(applicationContext) }
            val detailsViewModel = remember { DetailsViewModel(applicationContext) }

            DebrITHomeScreen(
                homeViewModel = homeViewModel,
                settingsViewModel = settingsViewModel,
                detailsViewModel = detailsViewModel,
                onPlayItem = { item ->
                    homeViewModel.resolveAndPlay(
                        item = item,
                        onStreamReady = { meta, resolved ->
                            val intent = PlayerActivity.createIntent(
                                context = this,
                                title = meta.name,
                                type = meta.type,
                                id = meta.id,
                                streamUrl = resolved.directUrl,
                                year = meta.releaseInfo?.toIntOrNull()
                            )
                            startActivity(intent)
                        },
                        onError = { msg ->
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                onPlayResolvedStream = { meta, resolved ->
                    val intent = PlayerActivity.createIntent(
                        context = this,
                        title = meta.name,
                        type = meta.type,
                        id = meta.id,
                        streamUrl = resolved.directUrl,
                        year = meta.releaseInfo?.toIntOrNull()
                    )
                    startActivity(intent)
                }
            )
        }
    }
}