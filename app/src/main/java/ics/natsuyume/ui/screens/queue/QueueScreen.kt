package ics.natsuyume.ui.screens.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ics.natsuyume.core.NatsuyumeEngineManager
import ics.natsuyume.ui.artwork.ArtworkCache
import ics.natsuyume.ui.screens.queue.widgets.QueueFabMenu
import ics.natsuyume.ui.screens.queue.widgets.QueueFloatingToolbar
import ics.natsuyume.ui.screens.queue.widgets.QueueProgressIndicator
import ics.natsuyume.ui.screens.queue.widgets.QueueTrackItem
import ics.natsuyume.ui.screens.universal.detail.model.formatAlbumDuration

@Composable
fun QueueScreen(
    modifier: Modifier = Modifier,
    isMiniPlayerVisible: Boolean = true,
    onClose: () -> Unit = {}
) {
    val queueTracks by NatsuyumeEngineManager.queueTracks.collectAsState()
    val queueTrackIndex by NatsuyumeEngineManager.queueTrackIndex.collectAsState()
    val currentTrack by NatsuyumeEngineManager.currentTrack.collectAsState()
    val isPlaying by NatsuyumeEngineManager.isPlaying.collectAsState()

    val hasMiniPlayer = isMiniPlayerVisible && currentTrack != null

    val activeIndex = when {
        queueTrackIndex in queueTracks.indices -> queueTrackIndex
        currentTrack != null -> queueTracks.indexOfFirst { it.path == currentTrack?.path }
        else -> -1
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Queue tracker
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 12.dp
                    )
            ) {
                QueueProgressIndicator(
                    currentTrack = if (activeIndex >= 0) activeIndex + 1 else 0,
                    totalTracks = queueTracks.size,
                    onBackClick = onClose,
                    onQueueClick = {
                        // Queue selector will be implemented later.
                    }
                )
            }

            // Track list
            if (queueTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (hasMiniPlayer) 200.dp else 96.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tracks in queue",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = if (hasMiniPlayer) 200.dp else 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = queueTracks,
                        key = { index, track -> "${index}_${track.path}" }
                    ) { index, track ->
                        val displayTitle = track.title.ifBlank {
                            track.path.substringAfterLast('/')
                        }
                        val displayArtist = track.artist.ifBlank {
                            "Unknown Artist"
                        }
                        val displayDuration = formatAlbumDuration(track.duration)
                        val isCurrent = index == activeIndex

                        var trackArtwork by remember(track.path) {
                            mutableStateOf<Any?>(ArtworkCache.peekTrackArtwork(track.path))
                        }
                        LaunchedEffect(track.path) {
                            if (trackArtwork == null) {
                                trackArtwork = ArtworkCache.getTrackArtwork(track.path)
                            }
                        }

                        QueueTrackItem(
                            title = displayTitle,
                            artist = displayArtist,
                            duration = displayDuration,
                            artwork = trackArtwork,
                            isCurrentTrack = isCurrent,
                            isPlaying = isCurrent && isPlaying,
                            onClick = {
                                NatsuyumeEngineManager.jumpToTrackByPath(track.path)
                            }
                        )
                    }
                }
            }
        }

        // Queue FAB menu
        QueueFabMenu(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = if (hasMiniPlayer) 184.dp else 80.dp)
        )

        // Queue floating toolbar
        QueueFloatingToolbar(
            isPlaying = isPlaying,
            onPlayClick = { NatsuyumeEngineManager.togglePlayPause() },
            onCloseClick = onClose,
            onAddSongClick = {},
            onSortClick = {},
            onSavePlaylistClick = {},
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (hasMiniPlayer) 120.dp else 16.dp)
                .zIndex(1f)
        )
    }
}