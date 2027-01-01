package com.debrit.tv.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

enum class TrackDialogType {
    AUDIO,
    SUBTITLES
}

@UnstableApi
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TrackSelectionDialog(
    type: TrackDialogType,
    tracks: Tracks,
    onDismiss: () -> Unit,
    onDisableTrackType: () -> Unit,
    onSelectTrack: (Tracks.Group, Int) -> Unit
) {
    val targetType = if (type == TrackDialogType.AUDIO) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
    val matchingGroups = tracks.groups.filter { it.type == targetType }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA000000)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 380.dp, max = 560.dp)
                .background(Color(0xFF161A24))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (type == TrackDialogType.AUDIO) "Seleccionar pista de audio" else "Seleccionar subtítulos",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            matchingGroups.forEach { group ->
                for (i in 0 until group.length) {
                    val format = group.getTrackFormat(i)
                    val lang = format.language ?: "und"
                    val label = format.label ?: format.sampleMimeType ?: "Pista ${i + 1}"
                    val channels = if (type == TrackDialogType.AUDIO && format.channelCount > 0) {
                        " (${format.channelCount}ch)"
                    } else {
                        ""
                    }
                    val activeMark = if (group.isTrackSelected(i)) "• " else ""

                    Button(onClick = { onSelectTrack(group, i) }) {
                        Text("$activeMark$lang - $label$channels")
                    }
                }
            }

            Button(onClick = onDisableTrackType) {
                Text(if (type == TrackDialogType.AUDIO) "Silenciar audio" else "Desactivar subtítulos")
            }

            Button(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    }
}
