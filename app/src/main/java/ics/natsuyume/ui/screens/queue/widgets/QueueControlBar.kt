package ics.natsuyume.ui.screens.queue.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ics.natsuyume.R

@Composable
fun QueueControlBar(
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onQueueClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Primary playback control.
        Button(
            onClick = onPlayClick,
            modifier = Modifier
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = ButtonDefaults.ContentPadding
        ) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.baseline_pause_24
                    else R.drawable.baseline_play_arrow_24
                ),
                contentDescription = if (isPlaying) "Pause" else "Play"
            )
        }

        // Queue selector occupies the remaining width.
        OutlinedButton(
            onClick = onQueueClick,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
            shape = RoundedCornerShape(20.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_queue_music_24),
                contentDescription = null
            )

            Text(
                text = "Queue"
            )
        }

        // Secondary close control.
        FilledTonalButton(
            onClick = onCloseClick,
            modifier = Modifier
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = ButtonDefaults.ContentPadding
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_close_24),
                contentDescription = "Close queue"
            )
        }
    }
}