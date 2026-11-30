package ics.natsuyume.ui.screens.queue.widgets

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import ics.natsuyume.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QueueFloatingToolbar(
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onCloseClick: () -> Unit,
    onAddSongClick: () -> Unit,
    onSortClick: () -> Unit,
    onSavePlaylistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = onCloseClick
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_close_24),
                    contentDescription = "Close queue"
                )
            }
        }
    ) {
        IconButton(onClick = onAddSongClick) {
            Icon(
                painter = painterResource(R.drawable.baseline_add_24),
                contentDescription = "Add song"
            )
        }

        IconButton(onClick = onSortClick) {
            Icon(
                painter = painterResource(R.drawable.baseline_sort_24),
                contentDescription = "Sort queue"
            )
        }

        IconButton(onClick = onSavePlaylistClick) {
            Icon(
                painter = painterResource(R.drawable.baseline_save_as_24),
                contentDescription = "Save as playlist"
            )
        }

        IconButton(onClick = onPlayClick) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.baseline_pause_24
                    else R.drawable.baseline_play_arrow_24
                ),
                contentDescription = if (isPlaying) "Pause" else "Play"
            )
        }
    }
}