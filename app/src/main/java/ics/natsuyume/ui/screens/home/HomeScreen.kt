
package ics.natsuyume.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ics.natsuyume.R
import ics.natsuyume.core.NatsuyumeEngineManager
import ics.natsuyume.ui.artwork.ArtworkCache
import ics.natsuyume.ui.screens.dev.DeveloperPanelScreen
import ics.natsuyume.ui.screens.home.sections.AlbumsSection
import ics.natsuyume.ui.screens.home.sections.ArtistsSection
import ics.natsuyume.ui.screens.home.sections.PlaylistsSection
import ics.natsuyume.ui.screens.home.sections.QuickAccessSection
import ics.natsuyume.ui.screens.nowplaying.NowPlayingScreen
import ics.natsuyume.ui.screens.queue.QueueScreen
import ics.natsuyume.ui.screens.universal.detail.UniversalDetailScreen
import ics.natsuyume.ui.screens.universal.detail.model.Album
import ics.natsuyume.ui.screens.universal.detail.model.Artist
import ics.natsuyume.ui.screens.universal.detail.model.DetailContent
import ics.natsuyume.ui.screens.universal.detail.model.groupTracksIntoAlbums
import ics.natsuyume.ui.screens.universal.detail.model.groupTracksIntoArtists
import ics.natsuyume.ui.widgets.MiniPlayer
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen() {
    // Now Playing transition.
    val transitionState = remember {
        SeekableTransitionState(false)
    }

    val transition = rememberTransition(
        transitionState = transitionState,
        label = "nowPlayingTransition"
    )

    // Album detail transition.
    val albumTransitionState = remember {
        SeekableTransitionState(false)
    }

    val albumTransition = rememberTransition(
        transitionState = albumTransitionState,
        label = "albumDetailTransition"
    )

    val scope = rememberCoroutineScope()

    var selectedDetail by remember {
        mutableStateOf<DetailContent?>(null)
    }

    var showDevPanel by rememberSaveable {
        mutableStateOf(false)
    }

    // Queue transition.
    val queueTransitionState = remember {
        SeekableTransitionState(false)
    }

    val queueTransition = rememberTransition(
        transitionState = queueTransitionState,
        label = "queueTransition"
    )

    val libraryTracks by NatsuyumeEngineManager.libraryTracks.collectAsState()
    val albumLibraryResult = remember(libraryTracks) {
        groupTracksIntoAlbums(libraryTracks)
    }
    val artistLibraryResult = remember(libraryTracks) {
        groupTracksIntoArtists(libraryTracks)
    }

    val homeListState = rememberLazyListState()
    val albumsCarouselState = rememberCarouselState { albumLibraryResult.albums.size }
    val artistsCarouselState = rememberCarouselState { artistLibraryResult.artists.size }
    val playlistsCarouselState = rememberCarouselState { 3 }

    // Artwork corner morphing for Now Playing.
    val artworkCornerPercent by remember(
        transitionState.currentState,
        transitionState.targetState,
        transitionState.fraction
    ) {
        derivedStateOf {
            val current = transitionState.currentState
            val target = transitionState.targetState
            val fraction = transitionState.fraction

            when {
                !current && !target -> 50
                current && target -> 8
                !current && target ->
                    (50 - (42 * fraction)).toInt().coerceIn(8, 50)
                current && !target ->
                    (8 + (42 * fraction)).toInt().coerceIn(8, 50)
                else -> 8
            }
        }
    }

    // System predictive Back controls the album shared transition.
    PredictiveBackHandler(
        enabled = albumTransitionState.currentState ||
                albumTransitionState.targetState
    ) { progress ->
        try {
            progress.collect { backEvent ->
                albumTransitionState.seekTo(
                    fraction = backEvent.progress,
                    targetState = false
                )
            }

            albumTransitionState.animateTo(false)
        } catch (e: CancellationException) {
            albumTransitionState.animateTo(true)
            throw e
        }
    }

    PredictiveBackHandler(
        enabled = queueTransitionState.currentState ||
                queueTransitionState.targetState
    ) { progress ->
        try {
            progress.collect { backEvent ->
                queueTransitionState.seekTo(
                    fraction = backEvent.progress,
                    targetState = false
                )
            }

            queueTransitionState.animateTo(false)
        } catch (e: CancellationException) {
            queueTransitionState.animateTo(true)
            throw e
        }
    }

    PredictiveBackHandler(
        enabled = transitionState.currentState ||
                transitionState.targetState
    ) { progress ->
        try {
            progress.collect { backEvent ->
                transitionState.seekTo(
                    fraction = backEvent.progress,
                    targetState = false
                )
            }

            transitionState.animateTo(false)
        } catch (e: CancellationException) {
            transitionState.animateTo(true)
            throw e
        }
    }

    SharedTransitionLayout {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Home screen: source of the album shared elements.
            albumTransition.AnimatedVisibility(
                visible = { !it },
                enter = EnterTransition.None,
                exit = ExitTransition.None
            ) {
                val homeVisibilityScope = this

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        LazyColumn(
                            state = homeListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 16.dp,
                                bottom = 120.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Natsuyume (Preview)",
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(onClick = { showDevPanel = true }) {
                                        Icon(
                                            painter = painterResource(R.drawable.baseline_settings_24),
                                            contentDescription = "Developer Diagnostics",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            item {
                                QuickAccessSection(
                                    onQueuesClick = {
                                        scope.launch {
                                            queueTransitionState.animateTo(true)
                                        }
                                    }
                                )
                            }

                            item {
                                AlbumsSection(
                                    albums = albumLibraryResult.albums,
                                    carouselState = albumsCarouselState,
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = homeVisibilityScope,
                                    onAlbumClick = { album ->
                                        scope.launch {
                                            selectedDetail = album
                                            albumTransitionState.animateTo(true)
                                        }
                                    }
                                )
                            }

                            item {
                                ArtistsSection(
                                    artists = artistLibraryResult.artists,
                                    carouselState = artistsCarouselState,
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = homeVisibilityScope,
                                    onArtistClick = { artist ->
                                        scope.launch {
                                            selectedDetail = artist
                                            albumTransitionState.animateTo(true)
                                        }
                                    }
                                )
                            }

                            item {
                                PlaylistsSection(
                                    carouselState = playlistsCarouselState,
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = homeVisibilityScope,
                                    onPlaylistClick = { playlist ->
                                        scope.launch {
                                            selectedDetail = playlist
                                            albumTransitionState.animateTo(true)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Queue screen.
            queueTransition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                QueueScreen(
                    modifier = Modifier.fillMaxSize(),
                    isMiniPlayerVisible = true,
                    onClose = {
                        scope.launch {
                            queueTransitionState.animateTo(false)
                        }
                    }
                )
            }

            // Universal detail: destination of shared elements.
            albumTransition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                selectedDetail?.let { detail ->
                    val detailTracks = when (detail) {
                        is Album -> albumLibraryResult.tracksByAlbumId[detail.id] ?: emptyList()
                        is Artist -> artistLibraryResult.tracksByArtistId[detail.id] ?: emptyList()
                        else -> null
                    }
                    UniversalDetailScreen(
                        content = detail,
                        tracks = detailTracks,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        albumTransitionState = albumTransitionState,
                        renderOverlay = !(transitionState.currentState || transitionState.targetState),
                        onBack = {
                            scope.launch {
                                albumTransitionState.animateTo(false)
                            }
                        },
                        onTrackClick = { index ->
                            if (!detailTracks.isNullOrEmpty()) {
                                NatsuyumeEngineManager.playTracks(
                                    tracks = detailTracks,
                                    startIndex = index,
                                    queueName = detail.title
                                )
                            }
                        },
                        onPlay = {
                            if (!detailTracks.isNullOrEmpty()) {
                                NatsuyumeEngineManager.playTracks(
                                    tracks = detailTracks,
                                    startIndex = 0,
                                    queueName = detail.title
                                )
                            }
                        },
                        onShuffle = {
                            if (!detailTracks.isNullOrEmpty()) {
                                NatsuyumeEngineManager.playTracks(
                                    tracks = detailTracks,
                                    startIndex = 0,
                                    queueName = detail.title,
                                    shuffle = true
                                )
                            }
                        }
                    )
                }
            }

            // Existing Now Playing mini-player.
            transition.AnimatedVisibility(
                visible = { !it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                HomeMiniPlayer(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility,
                    artworkCornerPercent = artworkCornerPercent,
                    onClick = {
                        scope.launch {
                            transitionState.animateTo(true)
                        }
                    }
                )
            }

            // Existing Now Playing scrim.
            transition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)
                        )
                )
            }

            // Existing Now Playing screen.
            transition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(animationSpec = tween(300)),
                exit = fadeOut(animationSpec = tween(300))
            ) {
                NowPlayingScreen(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility,
                    transitionState = transitionState,
                    artworkCornerPercent = artworkCornerPercent,
                    onCollapse = {
                        scope.launch {
                            transitionState.animateTo(false)
                        }
                    }
                )
            }

            // Developer Diagnostics Panel overlay
            if (showDevPanel) {
                BackHandler {
                    showDevPanel = false
                }
                DeveloperPanelScreen(
                    onDismiss = { showDevPanel = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HomeMiniPlayer(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    artworkCornerPercent: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTrack by NatsuyumeEngineManager.currentTrack.collectAsState()
    val track = currentTrack ?: return

    val isPlaying by NatsuyumeEngineManager.isPlaying.collectAsState()
    val playbackPosition by NatsuyumeEngineManager.playbackPosition.collectAsState()
    val duration by NatsuyumeEngineManager.duration.collectAsState()

    val effectiveDuration = if (duration > 0L) duration else track.duration
    val progress = if (effectiveDuration > 0L) {
        (playbackPosition.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val displayTitle = track.title.ifBlank { track.path.substringAfterLast('/') }
    val displayArtist = track.artist.ifBlank { "Unknown Artist" }
    val displayAlbum = track.album.ifBlank { "Unknown Album" }

    var trackArtwork by remember(track.path) {
        mutableStateOf<Any?>(ArtworkCache.peekTrackArtwork(track.path))
    }
    LaunchedEffect(track.path) {
        if (trackArtwork == null) {
            trackArtwork = ArtworkCache.getTrackArtwork(track.path)
        }
    }

    MiniPlayer(
        title = displayTitle,
        artist = displayArtist,
        album = displayAlbum,
        artwork = trackArtwork,
        isPlaying = isPlaying,
        progress = progress,
        onPlayPauseClick = { NatsuyumeEngineManager.togglePlayPause() },
        onPreviousClick = { NatsuyumeEngineManager.playPrevious() },
        onNextClick = { NatsuyumeEngineManager.playNext() },
        onClick = onClick,
        artworkCornerPercent = artworkCornerPercent,
        modifier = modifier,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope
    )
}
