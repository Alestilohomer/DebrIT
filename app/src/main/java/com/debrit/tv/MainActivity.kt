package com.debrit.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import com.debrit.tv.ui.DebrITHomeScreen
import com.debrit.tv.ui.settings.SettingsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel = remember { SettingsViewModel(applicationContext) }
            DebrITHomeScreen(
                settingsViewModel = settingsViewModel,
                onPlayItem = { item ->
                    val mode = settingsViewModel.state.engineMode.name
                    Toast.makeText(this, "Reproducir (${mode}): ${item.name}", Toast.LENGTH_SHORT).show()
                },
                onOpenDetails = { item ->
                    Toast.makeText(this, "Detalles: ${item.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}