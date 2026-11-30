package ics.natsuyume.ui.screens.queue

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ics.natsuyume.R
import ics.natsuyume.ui.screens.queue.widgets.QueueFabMenu
import ics.natsuyume.ui.screens.queue.widgets.QueueFloatingToolbar
import ics.natsuyume.ui.screens.queue.widgets.QueueHeader
import ics.natsuyume.ui.screens.queue.widgets.QueueProgressIndicator
import ics.natsuyume.ui.screens.queue.widgets.QueueTrackItem
import ics.natsuyume.ui.widgets.MiniPlayer

private data class SampleQueueTrack(
    val title: String,
    val artist: String,
    val duration: String,
    val artwork: Int
)

private val sampleQueueTracks = listOf(
    SampleQueueTrack("夏夢", "水瀬いのり", "4:59", R.drawable.albumcover),
    SampleQueueTrack("アイマイモコ", "水瀬いのり", "3:54", R.drawable.albumcover),
    SampleQueueTrack("Turquoise", "水瀬いのり", "4:12", R.drawable.albumcover),
    SampleQueueTrack("春空", "水瀬いのり", "4:36", R.drawable.albumcover),
    SampleQueueTrack("Starlight Museum", "水瀬いのり", "3:48", R.drawable.albumcover)
)

@Composable
fun QueueScreen(
    modifier: Modifier = Modifier,
    isMiniPlayerVisible: Boolean = true,
    onClose: () -> Unit = {}
) {
    var currentTrackIndex by remember {
        mutableIntStateOf(0)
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
                    currentTrack = currentTrackIndex + 1,
                    totalTracks = sampleQueueTracks.size,
                    onBackClick = onClose,
                    onQueueClick = {
                        // Queue selector will be implemented later.
                    }
                )
            }

            // Track list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = if (isMiniPlayerVisible) 200.dp else 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(sampleQueueTracks) { index, track ->
                    QueueTrackItem(
                        title = track.title,
                        artist = track.artist,
                        duration = track.duration,
                        artwork = track.artwork,
                        isCurrentTrack = index == currentTrackIndex,
                        isPlaying = index == currentTrackIndex,
                        onClick = {
                            currentTrackIndex = index
                        }
                    )
                }
            }
        }

        // Queue FAB menu
        QueueFabMenu(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = if (isMiniPlayerVisible) 184.dp else 80.dp)
        )

        // Queue floating toolbar
        QueueFloatingToolbar(
            isPlaying = true,
            onPlayClick = {},
            onCloseClick = onClose,
            onAddSongClick = {},
            onSortClick = {},
            onSavePlaylistClick = {},
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isMiniPlayerVisible) 120.dp else 16.dp)
                .zIndex(1f)
        )
    }
}