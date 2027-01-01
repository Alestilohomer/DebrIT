package com.debrit.tv

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.debrit.tv.ui.DebrITHomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DebrITHomeScreen(
                onPlayItem = { item ->
                    Toast.makeText(this, "Reproducir: ${item.name}", Toast.LENGTH_SHORT).show()
                },
                onOpenDetails = { item ->
                    Toast.makeText(this, "Detalles: ${item.name}", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}