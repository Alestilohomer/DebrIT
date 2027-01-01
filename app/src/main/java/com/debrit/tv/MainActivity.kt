package com.debrit.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import androidx.media3.common.util.UnstableApi
import com.debrit.tv.player.PlayerActivity
import com.debrit.tv.ui.DebrITHomeScreen
import com.debrit.tv.ui.settings.SettingsViewModel

@UnstableApi
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel = remember { SettingsViewModel(applicationContext) }
            DebrITHomeScreen(
                settingsViewModel = settingsViewModel,
                onPlayItem = { item ->
                    val demoStream = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
                    val intent = PlayerActivity.createIntent(
                        context = this,
                        title = item.name,
                        type = item.type,
                        id = item.id,
                        streamUrl = demoStream,
                        year = item.releaseInfo?.toIntOrNull()
                    )
                    startActivity(intent)
                },
                onOpenDetails = { item ->
                    Toast.makeText(this, "Detalles: ${item.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}