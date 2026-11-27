package com.example.music.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.music.core.theme.ArtistGray
import com.example.music.core.theme.OnBackground
import com.example.music.core.theme.Accent
import com.example.music.core.theme.Surface
import com.example.music.domain.model.EqPreset

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
) {
    val preferBrave by viewModel.preferBrave.collectAsStateWithLifecycle()
    val ignoredFolders by viewModel.ignoredFolders.collectAsStateWithLifecycle()
    val scanPrefs by viewModel.scanPrefs.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val localAudio by viewModel.localAudio.collectAsStateWithLifecycle()
    val karaoke by viewModel.karaoke.collectAsStateWithLifecycle()
    val announceTracks by viewModel.announceTracks.collectAsStateWithLifecycle()
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Surface)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = OnBackground,
                )
            }
            Text(
                "Ajustes",
                style = MaterialTheme.typography.headlineSmall,
                color = OnBackground,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
        Spacer(Modifier.height(16.dp))
        Text("Brave", style = MaterialTheme.typography.titleMedium, color = OnBackground)
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (viewModel.braveInstalled) "Instalado" else "No instalado",
            color = ArtistGray,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (!viewModel.braveInstalled) {
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = viewModel::installBrave,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnBackground),
            ) {
                Text("Instalar Brave")
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Web en Brave",
                color = OnBackground,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = preferBrave,
                onCheckedChange = viewModel::setPreferBrave,
                colors = SwitchDefaults.colors(checkedTrackColor = Accent),
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = viewModel::reopenBridge,
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnBackground),
        ) {
            Text("Reabrir puente")
        }
        Spacer(Modifier.height(24.dp))
        Text("Reproducción", style = MaterialTheme.typography.titleMedium, color = OnBackground)
        Spacer(Modifier.height(8.dp))
        Text("Música", color = OnBackground, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        SpeedChips(selected = playbackSpeed, onSelect = viewModel::setPlaybackSpeed)
        Spacer(Modifier.height(12.dp))
        Text("Podcasts y audiolibros", color = OnBackground, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        SpeedChips(selected = localAudio.spokenSpeed, onSelect = viewModel::setSpokenSpeed)
        Spacer(Modifier.height(16.dp))
        ScanSwitch(
            title = "Normalizar volumen",
            checked = localAudio.normalizeVolume,
            onCheckedChange = viewModel::setNormalizeVolume,
        )
        ScanSwitch(
            title = "Fundido corto",
            checked = localAudio.crossfadeEnabled,
            onCheckedChange = viewModel::setCrossfadeEnabled,
        )
        Spacer(Modifier.height(12.dp))
        Text("Ecualizador", color = OnBackground, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                EqPreset.OFF to "Off",
                EqPreset.BASS to "Graves",
                EqPreset.VOICE to "Voz",
                EqPreset.BRIGHT to "Brillo",
            ).forEach { (preset, label) ->
                val selected = localAudio.eqPreset == preset
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.setEqPreset(preset) },
                    label = { Text(label) },
                    modifier = Modifier.padding(end = 8.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent,
                        selectedLabelColor = Color.White,
                        labelColor = OnBackground,
                    ),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Manos libres", style = MaterialTheme.typography.titleMedium, color = OnBackground)
        Spacer(Modifier.height(8.dp))
        ScanSwitch(
            title = "Anunciar canción",
            checked = announceTracks,
            onCheckedChange = viewModel::setAnnounceTracks,
        )
        ScanSwitch(
            title = "Karaoke",
            checked = karaoke,
            onCheckedChange = viewModel::setKaraoke,
        )
        Spacer(Modifier.height(24.dp))
        Text("Biblioteca", style = MaterialTheme.typography.titleMedium, color = OnBackground)
        Spacer(Modifier.height(8.dp))
        ScanSwitch(
            title = "Mostrar ocultas",
            checked = scanPrefs.showHidden,
            onCheckedChange = viewModel::setShowHidden,
        )
        ScanSwitch(
            title = "Podcasts",
            checked = scanPrefs.showPodcasts,
            onCheckedChange = viewModel::setShowPodcasts,
        )
        ScanSwitch(
            title = "Audiolibros",
            checked = scanPrefs.showAudiobooks,
            onCheckedChange = viewModel::setShowAudiobooks,
        )
        Spacer(Modifier.height(16.dp))
        Text("Ocultas", style = MaterialTheme.typography.titleSmall, color = OnBackground)
        if (ignoredFolders.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Ninguna.", color = ArtistGray, style = MaterialTheme.typography.bodySmall)
        } else {
            ignoredFolders.sorted().forEach { path ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                        Text(
                            com.example.music.domain.library.TrackClassifier.folderLabel(path),
                            color = OnBackground,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            path,
                            color = ArtistGray,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    TextButton(onClick = { viewModel.unignoreFolder(path) }) {
                        Text("Mostrar", color = Accent)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScanSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    body: String = "",
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = OnBackground, style = MaterialTheme.typography.titleSmall)
            if (body.isNotBlank()) {
                Text(body, color = ArtistGray, style = MaterialTheme.typography.bodySmall)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Accent),
        )
    }
}

@Composable
private fun SpeedChips(
    selected: Float,
    onSelect: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(0.8f, 1.0f, 1.25f, 1.5f).forEach { speed ->
            val on = abs(selected - speed) < 0.01f
            FilterChip(
                selected = on,
                onClick = { onSelect(speed) },
                label = { Text(speedLabel(speed)) },
                modifier = Modifier.padding(end = 8.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent,
                    selectedLabelColor = Color.White,
                    labelColor = OnBackground,
                ),
            )
        }
    }
}

private fun speedLabel(speed: Float): String = when {
    abs(speed - 1.0f) < 0.01f -> "1×"
    abs(speed - 1.25f) < 0.01f -> "1.25×"
    abs(speed - 0.8f) < 0.01f -> "0.8×"
    else -> "1.5×"
}
