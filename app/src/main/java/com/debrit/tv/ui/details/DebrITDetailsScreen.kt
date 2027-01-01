package com.debrit.tv.ui.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.debrit.tv.core.model.MetaPreview
import com.debrit.tv.data.ResolvedStreamCandidate
import java.util.Locale

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DebrITDetailsScreen(
    item: MetaPreview,
    viewModel: DetailsViewModel,
    onBack: () -> Unit,
    onPlayStream: (MetaPreview, ResolvedStreamCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(item.id) {
        viewModel.resolveStreams(item)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015))
    ) {
        if (!item.background.isNullOrBlank()) {
            AsyncImage(
                model = item.background,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x660E1015),
                            Color(0xD90E1015),
                            Color(0xFF0E1015)
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 40.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier.widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onBack) {
                            Text("Volver")
                        }
                        val firstStream = viewModel.streams.firstOrNull()
                        if (firstStream != null) {
                            Button(onClick = { onPlayStream(item, firstStream) }) {
                                Text("Reproducir mejor stream")
                            }
                        }
                    }

                    if (!item.logo.isNullOrBlank()) {
                        AsyncImage(
                            model = item.logo,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            modifier = Modifier
                                .height(84.dp)
                                .widthIn(max = 360.dp)
                        )
                    } else {
                        Text(
                            text = item.name,
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = item.type.uppercase(Locale.US),
                            color = Color(0xFF6BA4FF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!item.releaseInfo.isNullOrBlank()) {
                            Text(
                                text = item.releaseInfo.orEmpty(),
                                color = Color(0xFFB8C2D4),
                                fontSize = 13.sp
                            )
                        }
                    }

                    Text(
                        text = item.description ?: "Sin sinopsis disponible.",
                        color = Color(0xFFD5DCE8),
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item(key = "streams_heading") {
                Text(
                    text = "Enlaces resueltos (AllDebrid / JSON)",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (viewModel.isResolving) {
                item(key = "loading") {
                    Text(
                        text = "Resolviendo streams en AllDebrid...",
                        color = Color(0xFF8AA4D6),
                        fontSize = 15.sp
                    )
                }
            }

            viewModel.errorMessage?.let { err ->
                item(key = "error") {
                    Text(
                        text = err,
                        color = Color(0xFFFF8A80),
                        fontSize = 14.sp
                    )
                }
            }

            items(
                items = viewModel.streams,
                key = { "${it.directUrl}_${it.label}" }
            ) { candidate ->
                StreamCandidateRow(
                    candidate = candidate,
                    onClick = { onPlayStream(item, candidate) }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StreamCandidateRow(
    candidate: ResolvedStreamCandidate,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = candidate.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = candidate.filename,
                    fontSize = 12.sp,
                    color = Color(0xFFC8D2E3),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (candidate.sizeBytes > 0L) {
                Text(
                    text = formatBytes(candidate.sizeBytes),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    if (gb >= 1.0) return String.format(Locale.US, "%.2f GB", gb)
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.0f MB", mb)
}
