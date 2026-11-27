package com.example.music.ui.library

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.VisibilityOff

import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.music.core.theme.ArtistGray
import com.example.music.core.theme.OnBackground
import com.example.music.core.theme.Accent
import com.example.music.core.theme.Surface
import com.example.music.core.theme.SurfaceElevated
import com.example.music.domain.model.BrowseMode
import com.example.music.domain.model.LibraryGroup
import com.example.music.domain.model.LibraryUiState
import com.example.music.domain.model.SortMode
import com.example.music.domain.model.Track
import com.example.music.domain.model.UserPlaylist
import com.example.music.ui.components.AlbumArt
import com.example.music.ui.components.MusicSnackbarHost
import com.example.music.ui.components.PlayingBars
import com.example.music.ui.components.formatBytes
import com.example.music.ui.components.formatMs
import com.example.music.ui.share.TrackShare
import com.example.music.ui.voice.VoiceMicButton
import com.example.music.ui.voice.rememberActivityVoiceViewModel

private val DeleteRed = Color(0xFFE53935)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
    showLockScreenBanner: Boolean = false,
    onEnableLockScreenControls: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onSearchYouTube: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val voiceVm = rememberActivityVoiceViewModel()
    val voiceUi by voiceVm.ui.collectAsStateWithLifecycle()
    val pagerScope = rememberCoroutineScope()
    val browseModes = remember { BrowseMode.entries.toList() }
    val pagerState = rememberPagerState(
        initialPage = browseModes.indexOf(ui.browse).coerceAtLeast(0),
        pageCount = { browseModes.size },
    )
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var playlistTrack by remember { mutableStateOf<Track?>(null) }
    var infoTrack by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var createPlaylistName by remember { mutableStateOf("") }
    var showDeletePlaylist by remember { mutableStateOf(false) }
    var showRenamePlaylist by remember { mutableStateOf(false) }
    var renamePlaylistName by remember { mutableStateOf("") }

    val mediaPermissions = remember {
        if (Build.VERSION.SDK_INT >= 33) {
            listOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            buildList {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT < 29) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    fun granted(): Boolean = mediaPermissions.any { permission ->
        permission != Manifest.permission.WRITE_EXTERNAL_STORAGE &&
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    var hasPermission by remember { mutableStateOf(granted()) }
    var permissionAsked by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = mediaPermissions.any { permission ->
            permission != Manifest.permission.WRITE_EXTERNAL_STORAGE && result[permission] == true
        } || granted()
        if (hasPermission) viewModel.loadTracks()
    }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.onDeleteConsentResult(result.resultCode == Activity.RESULT_OK)
    }

    fun requestPermissions() {
        permissionLauncher.launch(mediaPermissions.toTypedArray())
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            viewModel.loadTracks()
        } else if (!permissionAsked) {
            permissionAsked = true
            requestPermissions()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LibraryEvent.RequestDeleteConsent -> {
                    runCatching {
                        deleteConsentLauncher.launch(IntentSenderRequest.Builder(event.sender).build())
                    }
                }
                is LibraryEvent.OpenYouTubeSearch -> onSearchYouTube(event.query)
            }
        }
    }

    LaunchedEffect(notice) {
        val text = notice ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.consumeNotice()
    }

    LaunchedEffect(ui.groups, ui.visibleTracks, ui.homeAlbums) {
        val covers = buildList {
            addAll(ui.groups.mapNotNull { it.coverTrack() })
            addAll(ui.homeAlbums.mapNotNull { it.coverTrack() })
            addAll(ui.visibleTracks.take(24))
            addAll(ui.homeRecents.take(8))
            addAll(ui.homeLiked.take(8))
        }.distinctBy { it.id }.take(16)
        withContext(Dispatchers.IO) {
            covers.forEach { track ->
                runCatching {
                    com.example.music.data.local_music.EmbeddedArtwork.resolve(
                        context,
                        track.id,
                        track.mediaUri,
                        track.isVideo,
                    )
                }
            }
        }
    }

    BackHandler(enabled = ui.selecting || ui.pickingForPlaylist || ui.selectedGroupKey != null) {
        if (ui.selecting || ui.pickingForPlaylist) viewModel.exitSelection() else viewModel.closeGroup()
    }

    LaunchedEffect(ui.browse) {
        val page = browseModes.indexOf(ui.browse)
        if (page >= 0 && pagerState.targetPage != page) {
            pagerState.animateScrollToPage(page)
        }
    }
    LaunchedEffect(pagerState.settledPage) {
        val mode = browseModes.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
        if (mode != ui.browse && ui.selectedGroupKey == null && !ui.selecting && !ui.pickingForPlaylist) {
            viewModel.setBrowse(mode)
        }
    }

    val showSize = ui.sort == SortMode.SIZE_LARGE || ui.sort == SortMode.SIZE_SMALL

    fun shareTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        if (!TrackShare.share(context, tracks)) {
            pagerScope.launch { snackbar.showSnackbar("No se puede compartir") }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Surface)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (ui.selecting) {
                    IconButton(onClick = viewModel::exitSelection) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancelar selección", tint = OnBackground)
                    }
                } else if (ui.selectedGroupKey != null) {
                    IconButton(onClick = viewModel::closeGroup) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = OnBackground,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            ui.pickingForPlaylist -> {
                                val n = ui.selectedIds.size
                                when {
                                    n == 0 -> "Agregar a ${ui.selectedGroupTitle ?: "la lista"}"
                                    n == 1 -> "1 para agregar"
                                    else -> "$n para agregar"
                                }
                            }
                            ui.selecting -> {
                                val n = ui.selectedIds.size
                                if (n == 0) "Seleccionar" else if (n == 1) "1 seleccionada" else "$n seleccionadas"
                            }
                            else -> ui.selectedGroupTitle ?: "Tu biblioteca"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            ui.pickingForPlaylist -> "Marca una o varias. No se copia el archivo."
                            ui.selecting && ui.selectedPlaylistId != null ->
                                "Quitar de la lista no borra el archivo. Eliminar del teléfono es aparte."
                            ui.selecting -> "Toca para marcar. Agrégalas a la cola o bórralas."
                            else -> ui.countLabel.ifBlank { "Música de este teléfono" }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArtistGray,
                    )
                }
                if (ui.pickingForPlaylist) {
                    IconButton(onClick = viewModel::selectAllVisible) {
                        Icon(Icons.Filled.SelectAll, contentDescription = "Seleccionar todo", tint = OnBackground)
                    }
                    IconButton(
                        onClick = viewModel::confirmAddSelectedToPlaylist,
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = "Agregar a esta lista",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else Accent,
                        )
                    }
                } else if (ui.selecting) {
                    IconButton(onClick = viewModel::selectAllVisible) {
                        Icon(Icons.Filled.SelectAll, contentDescription = "Seleccionar todo", tint = OnBackground)
                    }
                    IconButton(
                        onClick = viewModel::playSelected,
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Reproducir seleccionadas",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else OnBackground,
                        )
                    }
                    IconButton(
                        onClick = viewModel::playSelectedNext,
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Filled.QueuePlayNext,
                            contentDescription = "Reproducir a continuación",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else OnBackground,
                        )
                    }
                    IconButton(
                        onClick = viewModel::addSelectedToQueue,
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = "Agregar a la cola de reproducción",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else OnBackground,
                        )
                    }
                    IconButton(
                        onClick = { shareTracks(viewModel.selectedForShare()) },
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Compartir",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else OnBackground,
                        )
                    }
                    if (ui.selectedPlaylistId != null) {
                        IconButton(
                            onClick = viewModel::removeSelectedFromPlaylist,
                            enabled = ui.selectedIds.isNotEmpty(),
                        ) {
                            Icon(
                                Icons.Filled.Remove,
                                contentDescription = "Quitar de esta lista",
                                tint = if (ui.selectedIds.isEmpty()) ArtistGray else Accent,
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (ui.selectedIds.isNotEmpty()) showDeleteConfirm = true },
                        enabled = ui.selectedIds.isNotEmpty(),
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Eliminar del dispositivo",
                            tint = if (ui.selectedIds.isEmpty()) ArtistGray else DeleteRed,
                        )
                    }
                } else {
                    if (ui.selectedPlaylistId != null) {
                        IconButton(onClick = {
                            renamePlaylistName = ui.selectedGroupTitle.orEmpty()
                            showRenamePlaylist = true
                        }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Renombrar lista", tint = OnBackground)
                        }
                        IconButton(onClick = viewModel::startAddToPlaylist) {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = "Agregar canciones",
                                tint = OnBackground,
                            )
                        }
                        IconButton(onClick = { showDeletePlaylist = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar lista", tint = DeleteRed)
                        }
                    }
                    if (ui.browse == BrowseMode.FOLDERS && ui.selectedGroupKey != null) {
                        IconButton(onClick = viewModel::ignoreCurrentFolder) {
                            Icon(Icons.Filled.VisibilityOff, contentDescription = "Ocultar carpeta", tint = OnBackground)
                        }
                    }
                    IconButton(onClick = viewModel::toggleSongSearch) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Buscar canciones del teléfono",
                            tint = if (ui.songSearchOpen) Accent else OnBackground,
                        )
                    }
                    VoiceMicButton(
                        state = voiceUi,
                        onTap = voiceVm::onMicTapped,
                        onPermissionDenied = voiceVm::onPermissionDenied,
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = OnBackground)
                    }
                    IconButton(onClick = viewModel::enterSelection) {
                        Icon(Icons.Filled.Checklist, contentDescription = "Seleccionar", tint = OnBackground)
                    }
                    if (!ui.isHome) {
                        SortMenu(current = ui.sort, onSelect = viewModel::setSort)
                    }
                }
            }
            if (ui.songSearchOpen) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ui.songQuery,
                    onValueChange = viewModel::setSongQuery,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Canciones, artistas o álbumes de este teléfono") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = ArtistGray)
                    },
                    trailingIcon = {
                        if (ui.songQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSongQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda", tint = ArtistGray)
                            }
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = SurfaceElevated,
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated,
                        focusedTextColor = OnBackground,
                        unfocusedTextColor = OnBackground,
                        cursorColor = Accent,
                        focusedPlaceholderColor = ArtistGray,
                        unfocusedPlaceholderColor = ArtistGray,
                    ),
                )
            }
            if (showLockScreenBanner && !ui.selecting && !ui.pickingForPlaylist) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceElevated)
                        .clickable(onClick = onEnableLockScreenControls)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Activa play, anterior y siguiente en bloqueo y en la notificación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Permitir", color = Accent, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (voiceUi.prompt.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    voiceUi.prompt,
                    color = Accent,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            if (!ui.selecting && !ui.pickingForPlaylist) {
                Spacer(Modifier.height(8.dp))
                BrowseChips(
                    selected = ui.browse,
                    onSelect = { mode ->
                        viewModel.setBrowse(mode)
                        pagerScope.launch {
                            val page = browseModes.indexOf(mode)
                            if (page >= 0) pagerState.animateScrollToPage(page)
                        }
                    },
                )
            }
            Spacer(Modifier.height(12.dp))

            PullToRefreshBox(
                isRefreshing = ui.refreshing,
                onRefresh = viewModel::loadTracks,
                modifier = Modifier.weight(1f),
            ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = ui.selectedGroupKey == null &&
                    !ui.selecting &&
                    !ui.pickingForPlaylist,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    !hasPermission -> {
                        EmptyMessage(
                            modifier = Modifier.fillMaxSize(),
                            title = "Permiso de audio",
                            body = "Para armar tu biblioteca necesitamos acceso a la música de este teléfono, incluida la carpeta Descargas.",
                            action = "Conceder permiso",
                            onAction = { requestPermissions() },
                        )
                    }
                    ui.isHome -> {
                        HomeLibrary(
                            ui = ui,
                            playerState = playerState,
                            onPlay = viewModel::play,
                            onOpenAlbum = viewModel::openAlbumGroup,
                            onSeeRecents = { viewModel.setBrowse(BrowseMode.RECENTS) },
                            onSeeLiked = { viewModel.setBrowse(BrowseMode.FAVORITES) },
                            onSeeAlbums = { viewModel.setBrowse(BrowseMode.ALBUMS) },
                            onSeePlaylists = { viewModel.setBrowse(BrowseMode.PLAYLISTS) },
                            onShare = { shareTracks(listOf(it)) },
                            onRefresh = viewModel::loadTracks,
                        )
                    }
                    ui.showingGroups && ui.groups.isEmpty() && ui.browse == BrowseMode.PLAYLISTS -> {
                        EmptyMessage(
                            modifier = Modifier.fillMaxSize(),
                            title = "Sin listas",
                            body = "Crea una lista para agrupar canciones y reproducirlas de un toque.",
                            action = "Nueva lista",
                            onAction = { showCreatePlaylist = true },
                        )
                    }
                    ui.showingGroups && ui.groups.isEmpty() -> {
                        EmptyMessage(
                            modifier = Modifier.fillMaxSize(),
                            title = "Sin resultados",
                            body = "No hay canciones visibles. Descarga un archivo de audio al teléfono o ábrelo desde Descargas y pulsa actualizar.",
                            action = "Actualizar",
                            onAction = { viewModel.loadTracks() },
                        )
                    }
                    !ui.showingGroups && ui.visibleTracks.isEmpty() && !ui.isHome -> {
                        val (title, body, action) = when {
                            ui.pickingForPlaylist -> Triple(
                                "Nada nuevo que agregar",
                                "Todas las canciones de este teléfono ya están en esta lista. No se copia ningún archivo.",
                                "Cerrar",
                            )
                            ui.selectedPlaylistId != null -> Triple(
                                "Lista vacía",
                                "Agrega canciones de tu teléfono. Solo se guarda el orden de reproducción; no se copia ningún archivo.",
                                "Agregar canciones",
                            )
                            ui.browse == BrowseMode.FAVORITES -> Triple(
                                "Sin queridas",
                                "Toca el corazón de una canción para guardarla aquí.",
                                "Actualizar",
                            )
                            ui.browse == BrowseMode.RECENTS -> Triple(
                                "Sin recientes",
                                "Las canciones que reproduzcas aparecerán en esta lista.",
                                "Actualizar",
                            )
                            else -> Triple(
                                "Sin canciones",
                                "No hay canciones visibles. Descarga un archivo de audio al teléfono o ábrelo desde Descargas y pulsa actualizar.",
                                "Actualizar",
                            )
                        }
                        EmptyMessage(
                            modifier = Modifier.fillMaxSize(),
                            title = title,
                            body = body,
                            action = action,
                            onAction = {
                                when {
                                    ui.pickingForPlaylist -> viewModel.exitSelection()
                                    ui.selectedPlaylistId != null -> viewModel.startAddToPlaylist()
                                    else -> viewModel.loadTracks()
                                }
                            },
                        )
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (!ui.selecting && ui.browse == BrowseMode.PLAYLISTS && ui.showingGroups) {
                                OutlinedButton(onClick = { showCreatePlaylist = true }) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Nueva lista", color = OnBackground)
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            if (!ui.selecting && !ui.pickingForPlaylist && !ui.showingGroups && ui.selectedGroupKey != null) {
                                GroupHeader(
                                    title = ui.selectedGroupTitle.orEmpty(),
                                    subtitle = ui.selectedGroupSubtitle ?: ui.countLabel,
                                    artworkUri = ui.selectedGroupArtwork,
                                    firstTrack = ui.visibleTracks.firstOrNull { !it.artworkUri.isNullOrBlank() }
                                        ?: ui.visibleTracks.firstOrNull(),
                                    onPlay = viewModel::playAll,
                                    onShuffle = viewModel::shuffleAll,
                                )
                                if (ui.selectedPlaylistId != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = viewModel::startAddToPlaylist,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                                contentDescription = null,
                                                tint = Accent,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Agregar", color = OnBackground)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                renamePlaylistName = ui.selectedGroupTitle.orEmpty()
                                                showRenamePlaylist = true
                                            },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = null, tint = Accent)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Renombrar", color = OnBackground)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            } else if (!ui.selecting && !ui.pickingForPlaylist && !ui.showingGroups) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = viewModel::playAll,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Accent,
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reproducir")
                                    }
                                    OutlinedButton(onClick = viewModel::shuffleAll) {
                                        Icon(Icons.Filled.Shuffle, contentDescription = null, tint = Accent)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Aleatorio", color = OnBackground)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                if (ui.showingGroups) {
                                    itemsIndexed(
                                        ui.groups,
                                        key = { index, group -> "g:$index:${group.key}" },
                                    ) { _, group ->
                                        val groupSelected = group.tracks.isNotEmpty() &&
                                            group.tracks.all { it.id in ui.selectedIds }
                                        GroupRow(
                                            group = group,
                                            selecting = ui.selecting,
                                            selected = groupSelected,
                                            onClick = {
                                                if (ui.selecting) viewModel.toggleSelectGroup(group)
                                                else viewModel.openGroup(group.key)
                                            },
                                            onLongClick = { viewModel.toggleSelectGroup(group) },
                                        )
                                    }
                                } else {
                                    itemsIndexed(
                                        ui.visibleTracks,
                                        key = { index, track -> "t:$index:${track.id}:${track.mediaUri}" },
                                    ) { index, track ->
                                        val isCurrent = playerState.currentTrack?.id == track.id
                                        val inPlaylist = ui.selectedPlaylistId != null && !ui.selecting && !ui.pickingForPlaylist
                                        TrackRow(
                                            track = track,
                                            isCurrent = isCurrent,
                                            isPlaying = isCurrent && playerState.isPlaying,
                                            isFavorite = track.id in ui.favoriteIds,
                                            showSize = showSize,
                                            selecting = ui.selecting,
                                            selected = track.id in ui.selectedIds,
                                            onClick = {
                                                if (ui.selecting) viewModel.toggleSelectTrack(track.id)
                                                else viewModel.play(track)
                                            },
                                            onLongClick = {
                                                when {
                                                    ui.selecting || ui.pickingForPlaylist ->
                                                        viewModel.toggleSelectTrack(track.id)
                                                    else -> shareTracks(listOf(track))
                                                }
                                            },
                                            onToggleFavorite = { viewModel.toggleLiked(track.id) },
                                            onPlayNext = { viewModel.playNext(track) },
                                            onMoveUp = if (inPlaylist && index > 0) {
                                                { viewModel.movePlaylistTrack(index, index - 1) }
                                            } else {
                                                null
                                            },
                                            onMoveDown = if (inPlaylist && index < ui.visibleTracks.lastIndex) {
                                                { viewModel.movePlaylistTrack(index, index + 1) }
                                            } else {
                                                null
                                            },
                                            onMore = { menuTrack = track },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        MusicSnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showDeleteConfirm) {
        val n = ui.selectedIds.size
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceElevated,
            title = { Text("Eliminar del dispositivo", color = OnBackground) },
            text = {
                Text(
                    text = if (n == 1) {
                        "Se borrará 1 archivo de este teléfono. No se puede deshacer."
                    } else {
                        "Se borrarán $n archivos de este teléfono. No se puede deshacer."
                    },
                    color = ArtistGray,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteSelected()
                    },
                ) {
                    Text("Eliminar", color = DeleteRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar", color = OnBackground)
                }
            },
        )
    }

    if (showDeletePlaylist) {
        AlertDialog(
            onDismissRequest = { showDeletePlaylist = false },
            containerColor = SurfaceElevated,
            title = { Text("Eliminar lista", color = OnBackground) },
            text = {
                Text(
                    "Se quita “${ui.selectedGroupTitle.orEmpty()}”. Las canciones siguen en el teléfono.",
                    color = ArtistGray,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeletePlaylist = false
                        viewModel.deleteCurrentPlaylist()
                    },
                ) {
                    Text("Eliminar", color = DeleteRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePlaylist = false }) {
                    Text("Cancelar", color = OnBackground)
                }
            },
        )
    }

    if (showRenamePlaylist) {
        AlertDialog(
            onDismissRequest = { showRenamePlaylist = false },
            containerColor = SurfaceElevated,
            title = { Text("Renombrar lista", color = OnBackground) },
            text = {
                OutlinedTextField(
                    value = renamePlaylistName,
                    onValueChange = { renamePlaylistName = it },
                    singleLine = true,
                    placeholder = { Text("Nombre") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent,
                        focusedTextColor = OnBackground,
                        unfocusedTextColor = OnBackground,
                        cursorColor = Accent,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = renamePlaylistName
                        showRenamePlaylist = false
                        viewModel.renameCurrentPlaylist(name)
                    },
                ) {
                    Text("Guardar", color = Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenamePlaylist = false }) {
                    Text("Cancelar", color = OnBackground)
                }
            },
        )
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = SurfaceElevated,
            title = { Text("Nueva lista", color = OnBackground) },
            text = {
                OutlinedTextField(
                    value = createPlaylistName,
                    onValueChange = { createPlaylistName = it },
                    singleLine = true,
                    placeholder = { Text("Nombre") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent,
                        focusedTextColor = OnBackground,
                        unfocusedTextColor = OnBackground,
                        cursorColor = Accent,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = createPlaylistName
                        showCreatePlaylist = false
                        createPlaylistName = ""
                        viewModel.createPlaylist(name, playlistTrack?.id)
                        playlistTrack = null
                    },
                ) {
                    Text("Crear", color = Accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreatePlaylist = false
                        createPlaylistName = ""
                    },
                ) {
                    Text("Cancelar", color = OnBackground)
                }
            },
        )
    }

    infoTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { infoTrack = null },
            containerColor = SurfaceElevated,
            title = { Text(track.title, color = OnBackground) },
            text = {
                Text(
                    buildString {
                        appendLine(track.artist)
                        appendLine(track.album)
                        appendLine(formatMs(track.durationMs))
                        if (track.sizeBytes > 0L) appendLine(formatBytes(track.sizeBytes))
                        track.mimeType?.takeIf { it.isNotBlank() }?.let { appendLine(it) }
                        if (track.folderPath.isNotBlank()) append(track.folderPath)
                    },
                    color = ArtistGray,
                )
            },
            confirmButton = {
                TextButton(onClick = { infoTrack = null }) {
                    Text("Cerrar", color = Accent)
                }
            },
        )
    }

    menuTrack?.let { track ->
        ModalBottomSheet(
            onDismissRequest = { menuTrack = null },
            containerColor = SurfaceElevated,
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Text(
                    track.title,
                    color = OnBackground,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SheetAction("Compartir") {
                    shareTracks(listOf(track))
                    menuTrack = null
                }
                SheetAction("Seleccionar") {
                    viewModel.startSelection(track.id)
                    menuTrack = null
                }
                SheetAction("Reproducir a continuación") {
                    viewModel.playNext(track)
                    menuTrack = null
                }
                SheetAction("Agregar al final de la cola") {
                    viewModel.addToQueue(track)
                    menuTrack = null
                }
                SheetAction("Agregar a una lista") {
                    playlistTrack = track
                    menuTrack = null
                }
                SheetAction("Ir al álbum") {
                    viewModel.openAlbum(track)
                    menuTrack = null
                }
                SheetAction("Ir al artista") {
                    viewModel.openArtist(track)
                    menuTrack = null
                }
                SheetAction("Información") {
                    infoTrack = track
                    menuTrack = null
                }
                SheetAction("Buscar en YouTube") {
                    viewModel.searchOnYouTube(track)
                    menuTrack = null
                }
                if (ui.selectedPlaylistId != null) {
                    SheetAction("Quitar de esta lista") {
                        viewModel.removeFromCurrentPlaylist(track.id)
                        menuTrack = null
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    val sheetTrack = playlistTrack
    if (sheetTrack != null && !showCreatePlaylist) {
        ModalBottomSheet(
            onDismissRequest = { playlistTrack = null },
            containerColor = SurfaceElevated,
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Text(
                    "Agregar a una lista",
                    color = OnBackground,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                SheetAction("Nueva lista") {
                    showCreatePlaylist = true
                }
                ui.playlists.forEach { playlist ->
                    SheetAction(playlist.name) {
                        viewModel.addToPlaylist(playlist.id, sheetTrack.id)
                        playlistTrack = null
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun BrowseChips(
    selected: BrowseMode,
    onSelect: (BrowseMode) -> Unit,
) {
    val chips = listOf(
        BrowseMode.HOME to "Inicio",
        BrowseMode.SONGS to "Canciones",
        BrowseMode.PLAYLISTS to "Listas",
        BrowseMode.FOLDERS to "Carpetas",
        BrowseMode.ARTISTS to "Artistas",
        BrowseMode.ALBUMS to "Álbumes",
        BrowseMode.FAVORITES to "Queridas",
        BrowseMode.RECENTS to "Recientes",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { (mode, label) ->
            FilterChip(
                selected = selected == mode,
                onClick = { onSelect(mode) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent,
                    selectedLabelColor = Color.White,
                    containerColor = SurfaceElevated,
                    labelColor = OnBackground,
                ),
            )
        }
    }
}

@Composable
private fun SortMenu(
    current: SortMode,
    onSelect: (SortMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        SortMode.TITLE to "Título A–Z",
        SortMode.DATE_NEW to "Más recientes",
        SortMode.DATE_OLD to "Más antiguas",
        SortMode.SIZE_LARGE to "Más pesadas",
        SortMode.SIZE_SMALL to "Más livianas",
    )
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Ordenar", tint = OnBackground)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = SurfaceElevated,
        ) {
            options.forEach { (mode, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            color = if (mode == current) Accent else OnBackground,
                        )
                    },
                    onClick = {
                        onSelect(mode)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SheetAction(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, color = OnBackground, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun GroupHeader(
    title: String,
    subtitle: String,
    artworkUri: String?,
    firstTrack: Track?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlbumArt(
            artworkUri = firstTrack?.artworkUri ?: artworkUri,
            contentDescription = title,
            size = 120.dp,
            trackId = firstTrack?.id,
            mediaUri = firstTrack?.mediaUri,
            isVideo = firstTrack?.isVideo == true,
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = OnBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = ArtistGray, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Reproducir")
                }
                OutlinedButton(onClick = onShuffle) {
                    Icon(Icons.Filled.Shuffle, contentDescription = null, tint = Accent)
                }
            }
        }
    }
}

@Composable
private fun HomeLibrary(
    ui: LibraryUiState,
    playerState: com.example.music.domain.model.PlayerState,
    onPlay: (Track) -> Unit,
    onOpenAlbum: (LibraryGroup) -> Unit,
    onSeeRecents: () -> Unit,
    onSeeLiked: () -> Unit,
    onSeeAlbums: () -> Unit,
    onSeePlaylists: () -> Unit,
    onShare: (Track) -> Unit,
    onRefresh: () -> Unit,
) {
    if (ui.homeRecents.isEmpty() && ui.homeLiked.isEmpty() && ui.homeAlbums.isEmpty()) {
        EmptyMessage(
            modifier = Modifier.fillMaxSize(),
            title = "Sin canciones",
            body = "No hay canciones visibles. Descarga un archivo de audio al teléfono o ábrelo desde Descargas y desliza para actualizar.",
            action = "Actualizar",
            onAction = onRefresh,
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (ui.homeRecents.isNotEmpty()) {
            item {
                HomeSectionTitle("Recientes", onSeeAll = onSeeRecents)
                HomeTrackRow(ui.homeRecents, playerState, ui.favoriteIds, onPlay, onShare)
            }
        }
        if (ui.homeLiked.isNotEmpty()) {
            item {
                HomeSectionTitle("Queridas", onSeeAll = onSeeLiked)
                HomeTrackRow(ui.homeLiked, playerState, ui.favoriteIds, onPlay, onShare)
            }
        }
        if (ui.playlists.isNotEmpty()) {
            item {
                HomeSectionTitle("Listas", onSeeAll = onSeePlaylists)
            }
        }
        if (ui.homeAlbums.isNotEmpty()) {
            item { HomeSectionTitle("Álbumes", onSeeAll = onSeeAlbums) }
            items(ui.homeAlbums.chunked(2), key = { row -> row.joinToString { it.key } }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { group ->
                        AlbumTile(
                            group = group,
                            onClick = { onOpenAlbum(group) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun HomeSectionTitle(title: String, onSeeAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = OnBackground)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onSeeAll) {
            Text("Ver todo", color = Accent)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeTrackRow(
    tracks: List<Track>,
    playerState: com.example.music.domain.model.PlayerState,
    favoriteIds: Set<String>,
    onPlay: (Track) -> Unit,
    onShare: (Track) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(tracks, key = { it.id }) { track ->
            Column(
                modifier = Modifier
                    .width(120.dp)
                    .combinedClickable(
                        onClick = { onPlay(track) },
                        onLongClick = { onShare(track) },
                    ),
            ) {
                Box {
                    AlbumArt(track = track, size = 120.dp)
                    if (playerState.currentTrack?.id == track.id && playerState.isPlaying) {
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            PlayingBars()
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    track.title,
                    color = if (track.id in favoriteIds || playerState.currentTrack?.id == track.id) Accent else OnBackground,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track.artist,
                    color = ArtistGray,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AlbumTile(
    group: LibraryGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cover = group.coverTrack()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        AlbumArt(
            artworkUri = cover?.artworkUri ?: group.artworkUri,
            contentDescription = group.title,
            size = 156.dp,
            trackId = cover?.id,
            mediaUri = cover?.mediaUri,
            isVideo = cover?.isVideo == true,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            group.title,
            color = OnBackground,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            group.subtitle,
            color = ArtistGray,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupRow(
    group: LibraryGroup,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    selecting: Boolean = false,
    selected: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) SurfaceElevated else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (selected) "Seleccionada" else "No seleccionada",
                tint = if (selected) Accent else ArtistGray,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(24.dp),
            )
        }
        val cover = group.coverTrack()
        AlbumArt(
            artworkUri = cover?.artworkUri ?: group.artworkUri,
            contentDescription = group.title,
            size = 56.dp,
            trackId = cover?.id,
            mediaUri = cover?.mediaUri,
            isVideo = cover?.isVideo == true,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title,
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = group.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ArtistGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!selecting) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ArtistGray,
            )
        }
    }
}

@Composable
private fun EmptyMessage(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = OnBackground)
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = ArtistGray)
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White),
            ) {
                Text(action)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    isFavorite: Boolean = false,
    showSize: Boolean = false,
    selecting: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onMore: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected || isCurrent) SurfaceElevated else Color.Transparent)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier.clickable(onClick = onClick)
                },
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (selected) "Seleccionada" else "No seleccionada",
                tint = if (selected) Accent else ArtistGray,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(24.dp),
            )
        }
        AlbumArt(track = track, size = 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Accent else OnBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append(track.artist)
                    append(" · ")
                    append(formatMs(track.durationMs))
                    if (showSize) {
                        append(" · ")
                        append(formatBytes(track.sizeBytes))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = ArtistGray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!selecting && onMoveUp != null) {
            IconButton(onClick = onMoveUp, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = "Subir",
                    tint = OnBackground,
                )
            }
        }
        if (!selecting && onMoveDown != null) {
            IconButton(onClick = onMoveDown, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Bajar",
                    tint = OnBackground,
                )
            }
        }
        if (!selecting && onPlayNext != null && onMoveUp == null && onMoveDown == null) {
            IconButton(
                onClick = onPlayNext,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.QueuePlayNext,
                    contentDescription = "Reproducir a continuación",
                    tint = ArtistGray,
                )
            }
        }
        if (!selecting && onMore != null) {
            IconButton(
                onClick = onMore,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Más acciones",
                    tint = ArtistGray,
                )
            }
        }
        if (!selecting && onToggleFavorite != null) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Quitar de queridas" else "Marcar como querida",
                    tint = if (isFavorite) Accent else ArtistGray,
                )
            }
        }
        if (isPlaying) {
            PlayingBars()
        }
    }
}
