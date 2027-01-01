package com.debrit.tv.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeroBanner(
    item: MetaPreview?,
    onPlayClick: (MetaPreview) -> Unit,
    onDetailsClick: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(310.dp)
            .background(Color(0xFF0E1015))
    ) {
        Crossfade(targetState = item, label = "hero_crossfade") { current ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (!current?.background.isNullOrBlank()) {
                    AsyncImage(
                        model = current?.background,
                        contentDescription = current?.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Degradado izquierdo y inferior para legibilidad sin blur en GPU
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xEE0E1015),
                                    Color(0xAA0E1015),
                                    Color(0x220E1015)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x550E1015),
                                    Color(0xFF0E1015)
                                )
                            )
                        )
                )

                if (current != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 32.dp, bottom = 28.dp, end = 32.dp)
                            .widthIn(max = 540.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!current.logo.isNullOrBlank()) {
                            AsyncImage(
                                model = current.logo,
                                contentDescription = current.name,
                                contentScale = ContentScale.Fit,
                                alignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(72.dp)
                                    .widthIn(max = 320.dp)
                            )
                        } else {
                            Text(
                                text = current.name,
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!current.releaseInfo.isNullOrBlank()) {
                            Text(
                                text = current.releaseInfo.orEmpty(),
                                color = Color(0xFFB8C2D4),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (!current.description.isNullOrBlank()) {
                            Text(
                                text = current.description.orEmpty(),
                                color = Color(0xFFD5DCE8),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            Button(onClick = { onPlayClick(current) }) {
                                Text("Reproducir")
                            }
                            Button(onClick = { onDetailsClick(current) }) {
                                Text("Detalles")
                            }
                        }
                    }
                }
            }
        }
    }
}
