package com.debrit.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.debrit.tv.core.model.MetaPreview

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HeroBanner(
    item: MetaPreview,
    onPlayClick: (MetaPreview) -> Unit,
    onDetailsClick: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgUrl = item.background ?: item.poster
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .background(Color(0xFF090B10))
    ) {
        if (!bgUrl.isNullOrBlank()) {
            AsyncImage(
                model = bgUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF141A29),
                                Color(0xFF0C0F17),
                                Color(0xFF090B10)
                            )
                        )
                    )
            )
        }

        // Degradado lateral para legibilidad del texto
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF0090B10),
                        0.52f to Color(0x99090B10),
                        1.0f to Color(0x22090B10)
                    )
                )
        )

        // Fundido inferior hacia las filas de carátulas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to Color(0x44090B10),
                        1.0f to Color(0xFF090B10)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 28.dp, end = 28.dp, bottom = 24.dp)
                .widthIn(max = 580.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!item.logo.isNullOrBlank()) {
                AsyncImage(
                    model = item.logo,
                    contentDescription = item.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(64.dp)
                )
            } else {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5F7FA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item.releaseInfo?.takeIf { it.isNotBlank() }?.let { year ->
                    Text(
                        text = year,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD0D6E2)
                    )
                }
                Text(
                    text = item.type.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9AA5B8),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            item.description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFC7CEDB),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onPlayClick(item) },
                    shape = ButtonDefaults.shape(shape = shape),
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0xFFF5F7FA),
                        contentColor = Color(0xFF090B10),
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color(0xFF090B10)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.height(0.dp).padding(horizontal = 3.dp))
                    Text("Reproducir", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { onDetailsClick(item) },
                    shape = ButtonDefaults.shape(shape = shape),
                    colors = ButtonDefaults.colors(
                        containerColor = Color(0x4D171C28),
                        contentColor = Color(0xFFF5F7FA),
                        focusedContainerColor = Color(0x88242C3D),
                        focusedContentColor = Color.White
                    ),
                    modifier = Modifier.border(1.dp, Color(0x38FFFFFF), shape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.height(0.dp).padding(horizontal = 3.dp))
                    Text("Detalles")
                }
            }
        }
    }
}