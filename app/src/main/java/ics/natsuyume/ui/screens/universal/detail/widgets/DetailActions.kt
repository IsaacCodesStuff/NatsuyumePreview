package ics.natsuyume.ui.screens.universal.detail.widgets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ics.natsuyume.R


@Composable
fun DetailActions(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = with(animatedVisibilityScope) {
            modifier.animateEnterExit(
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 450,
                        delayMillis = 180
                    )
                ) + slideInHorizontally(
                    animationSpec = tween(
                        durationMillis = 450,
                        delayMillis = 180
                    ),
                    initialOffsetX = { it / 2 }
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 250)
                ) + slideOutHorizontally(
                    animationSpec = tween(durationMillis = 250),
                    targetOffsetX = { it / 2 }
                )
            )
        },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = onShuffle,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_shuffle_24),
                contentDescription = "Shuffle",
                modifier = Modifier.size(26.dp)
            )
        }

        FilledIconButton(
            onClick = onPlay,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.baseline_play_arrow_24),
                contentDescription = "Play",
                modifier = Modifier.size(28.dp)
            )
        }
    }
}