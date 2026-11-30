package ics.natsuyume.ui.screens.home

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ics.natsuyume.ui.screens.home.sections.AlbumsSection
import ics.natsuyume.ui.screens.home.sections.ArtistsSection
import ics.natsuyume.ui.screens.home.sections.PlaylistsSection
import ics.natsuyume.ui.screens.home.sections.QuickAccessSection
import ics.natsuyume.ui.screens.nowplaying.NowPlayingScreen
import ics.natsuyume.ui.screens.universal.detail.UniversalDetailScreen
import ics.natsuyume.ui.screens.universal.detail.model.DetailContent
import ics.natsuyume.ui.screens.queue.QueueScreen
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

    // Queue transition.
    val queueTransitionState = remember {
        SeekableTransitionState(false)
    }

    val queueTransition = rememberTransition(
        transitionState = queueTransitionState,
        label = "queueTransition"
    )

    val homeListState = rememberLazyListState()
    val albumsCarouselState = rememberCarouselState { 3 }
    val artistsCarouselState = rememberCarouselState { 3 }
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
                                Text(
                                    text = "Natsuyume (Preview)",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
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
                    UniversalDetailScreen(
                        content = detail,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        albumTransitionState = albumTransitionState,
                        onBack = {
                            scope.launch {
                                albumTransitionState.animateTo(false)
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
                MiniPlayer(
                    title = "夏夢",
                    artist = "水瀬いのり",
                    album = "アイマイモコ",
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
        }
    }
}