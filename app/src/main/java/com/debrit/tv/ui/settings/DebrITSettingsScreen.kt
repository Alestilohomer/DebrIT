package com.debrit.tv.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.debrit.tv.core.database.AddonSourceEntity
import com.debrit.tv.core.player.DolbyVisionMode
import com.debrit.tv.core.player.PlayerEngineMode

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DebrITSettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val state = viewModel.state
    val deviceCode = viewModel.traktDeviceCode

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1015)),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Ajustes de DebrIT",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
            viewModel.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = Color(0xFF6BA4FF),
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        item {
            SettingsCard(title = "Fuentes JSON (Múltiples addons Stremio / Nuvio)") {
                TvInputField(
                    label = "Añadir URL de manifest.json o JSON pegado",
                    value = state.addonInput,
                    onValueChange = viewModel::updateAddonInput
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = viewModel::validateAndAddAddon) {
                        Text("Añadir addon")
                    }
                    Button(onClick = viewModel::saveAllSettings) {
                        Text("Guardar ajustes")
                    }
                }

                if (viewModel.addons.isEmpty()) {
                    Text(
                        text = "Aún no hay addons guardados en la base de datos.",
                        color = Color(0xFF9AA5B8),
                        fontSize = 13.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        viewModel.addons.forEach { addon ->
                            AddonSourceRow(
                                addon = addon,
                                onToggle = { viewModel.toggleAddonEnabled(addon) },
                                onDelete = { viewModel.deleteAddon(addon) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "TMDb y AllDebrid") {
                TvInputField(
                    label = "API Key de TMDb (carátulas, backdrops, clearlogos)",
                    value = state.tmdbApiKey,
                    onValueChange = viewModel::updateTmdbApiKey
                )
                TvInputField(
                    label = "API Key de AllDebrid",
                    value = state.allDebridApiKey,
                    onValueChange = viewModel::updateAllDebridApiKey
                )
                Button(onClick = viewModel::saveAllSettings) {
                    Text("Guardar claves")
                }
            }
        }

        item {
            SettingsCard(title = "Sincronización Trakt (Device Code)") {
                TvInputField(
                    label = "Trakt Client ID",
                    value = state.traktClientId,
                    onValueChange = viewModel::updateTraktClientId
                )
                TvInputField(
                    label = "Trakt Client Secret",
                    value = state.traktClientSecret,
                    onValueChange = viewModel::updateTraktClientSecret
                )

                val isLinked = state.traktAccessToken.isNotBlank()
                Text(
                    text = if (isLinked) "Estado: Vinculado (Seguir viendo activo en Inicio)" else "Estado: No vinculado",
                    color = if (isLinked) Color(0xFF9DE0AD) else Color(0xFFB0B7C3),
                    fontSize = 13.sp
                )

                if (deviceCode != null) {
                    Text(
                        text = "Entra en ${deviceCode.verificationUrl} e introduce: ${deviceCode.userCode}",
                        color = Color(0xFFFFD166),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = viewModel::startTraktDeviceAuth) {
                        Text(if (viewModel.isPollingTrakt) "Esperando aprobación..." else "Vincular Trakt")
                    }
                    if (isLinked) {
                        Button(onClick = viewModel::disconnectTrakt) {
                            Text("Desvincular")
                        }
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Reproductor, AFR, Passthrough y Dolby Vision") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { viewModel.setEngineMode(PlayerEngineMode.MEDIA3_INTERNAL) }) {
                        Text(
                            if (state.engineMode == PlayerEngineMode.MEDIA3_INTERNAL) "• Media3 Interno"
                            else "Media3 Interno"
                        )
                    }
                    Button(onClick = { viewModel.setEngineMode(PlayerEngineMode.EXTERNAL_KODI) }) {
                        Text(
                            if (state.engineMode == PlayerEngineMode.EXTERNAL_KODI) "• Externo Kodi"
                            else "Externo Kodi"
                        )
                    }
                    Button(onClick = { viewModel.setEngineMode(PlayerEngineMode.EXTERNAL_CUSTOM) }) {
                        Text(
                            if (state.engineMode == PlayerEngineMode.EXTERNAL_CUSTOM) "• Externo Custom"
                            else "Externo Custom"
                        )
                    }
                }

                TvInputField(
                    label = "Paquete reproductor externo (ej. org.xbmc.kodi)",
                    value = state.externalPackageName,
                    onValueChange = viewModel::updateExternalPackage
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { viewModel.setAutoFrameRate(!state.enableAutoFrameRate) }) {
                        Text("AFR: ${if (state.enableAutoFrameRate) "ON" else "OFF"}")
                    }
                    Button(onClick = { viewModel.setResolutionMatch(!state.enableResolutionMatch) }) {
                        Text("Resolución auto: ${if (state.enableResolutionMatch) "ON" else "OFF"}")
                    }
                    Button(onClick = { viewModel.setAudioPassthrough(!state.enableAudioPassthrough) }) {
                        Text("Passthrough: ${if (state.enableAudioPassthrough) "ON" else "OFF"}")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { viewModel.setDolbyVisionMode(DolbyVisionMode.NATIVE) }) {
                        Text(if (state.dolbyVisionMode == DolbyVisionMode.NATIVE) "• DV Nativo" else "DV Nativo")
                    }
                    Button(onClick = { viewModel.setDolbyVisionMode(DolbyVisionMode.CONVERT_P7_TO_P8_FALLBACK) }) {
                        Text(
                            if (state.dolbyVisionMode == DolbyVisionMode.CONVERT_P7_TO_P8_FALLBACK) "• P7 -> P8.1 Fallback"
                            else "P7 -> P8.1 Fallback"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AddonSourceRow(
    addon: AddonSourceEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0F16))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = addon.name,
                color = if (addon.isEnabled) Color.White else Color(0xFF7B8599),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = addon.manifestUrl.ifBlank { "JSON local (${addon.id})" },
                color = Color(0xFF8AA4D6),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onToggle) {
                Text(if (addon.isEnabled) "Activo" else "Pausado")
            }
            Button(onClick = onDelete) {
                Text("Borrar")
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF151923))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
private fun TvInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color(0xFFB8C2D4),
            fontSize = 13.sp
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(Color(0xFF4F8CFF)),
            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C0F16))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}