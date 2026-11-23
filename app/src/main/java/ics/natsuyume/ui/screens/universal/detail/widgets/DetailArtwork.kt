package ics.natsuyume.ui.screens.universal.detail.widgets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ics.natsuyume.ui.artwork.ArtworkLoader
import ics.natsuyume.ui.transitions.AlbumSharedKeys

@Composable
fun DetailArtwork(
    artwork: Any?,
    title: String,
    albumId: String,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
) {
    val sharedContentState = with(sharedTransitionScope) {
        rememberSharedContentState(
            AlbumSharedKeys.artwork(albumId)
        )
    }

    val artworkCornerDp = animatedVisibilityScope
        .transition
        .animateDp(label = "detailArtworkCorner") { state ->
            when (state) {
                EnterExitState.Visible -> 0.dp
                else -> 24.dp
            }
        }.value

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(480.dp),
        contentAlignment = Alignment.Center
    ) {
        ArtworkLoader(
            artwork = artwork,
            contentDescription = title,
            modifier = with(sharedTransitionScope) {
                Modifier
                    .fillMaxSize()
                    .sharedElement(
                        sharedContentState = sharedContentState,
                        animatedVisibilityScope = animatedVisibilityScope
                    )
                    .clip(RoundedCornerShape(artworkCornerDp))
            }
        )
    }
}