package com.debrit.tv.ui.search

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.debrit.tv.core.model.MetaPreview

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DebrITSearchScreen(
    viewModel: SearchViewModel,
    onOpenDetails: (MetaPreview) -> Unit,
    onPlayDirect: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015))
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Buscar",
            color = Color.White,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = viewModel.query,
                onValueChange = viewModel::updateQuery,
                singleLine = true,
                cursorBrush = SolidColor(Color(0xFF4F8CFF)),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF161A24), RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
            if (viewModel.query.isNotEmpty()) {
                Button(onClick = viewModel::clear) {
                    Text("Limpiar")
                }
            }
        }

        if (viewModel.isSearching) {
            Text(
                text = "Buscando en catálogos JSON...",
                color = Color(0xFF8AA4D6),
                fontSize = 14.sp
            )
        }

        viewModel.statusMessage?.let { msg ->
            Text(
                text = msg,
                color = Color(0xFFB0B7C3),
                fontSize = 14.sp
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = viewModel.results,
                key = { "${it.type}_${it.id}" },
                contentType = { "search_result_row" }
            ) { item ->
                SearchResultRow(
                    item = item,
                    onOpenDetails = { onOpenDetails(item) },
                    onPlayDirect = { onPlayDirect(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SearchResultRow(
    item: MetaPreview,
    onOpenDetails: () -> Unit,
    onPlayDirect: () -> Unit
) {
    Card(
        onClick = onOpenDetails,
        shape = CardDefaults.shape(RoundedCornerShape(10.dp)),
        scale = CardDefaults.scale(focusedScale = 1.02f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color(0xFF4F8CFF)),
                shape = RoundedCornerShape(10.dp)
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF151923))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(114.dp)
                    .background(Color(0xFF1F2533), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (!item.poster.isNullOrBlank()) {
                    AsyncImage(
                        model = item.poster,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = item.type.take(3).uppercase(),
                        color = Color(0xFF9AA5B8),
                        fontSize = 11.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.name,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val metaLine = listOfNotNull(
                    item.type.uppercase(),
                    item.releaseInfo?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")

                Text(
                    text = metaLine,
                    color = Color(0xFF6BA4FF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = item.description ?: "Sin sinopsis disponible.",
                    color = Color(0xFFB8C2D4),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPlayDirect) {
                    Text("Reproducir")
                }
                Button(onClick = onOpenDetails) {
                    Text("Detalles")
                }
            }
        }
    }
}
