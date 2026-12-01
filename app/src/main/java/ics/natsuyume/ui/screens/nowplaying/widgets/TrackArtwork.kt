package ics.natsuyume.ui.screens.nowplaying.widgets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ics.natsuyume.R
import ics.natsuyume.ui.artwork.ArtworkLoader

@Composable
fun TrackArtwork(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    artworkCornerPercent: Int,
    modifier: Modifier = Modifier,
    artwork: Any? = null
) {
    val sharedModifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(
                key = "album_artwork"
            ),
            animatedVisibilityScope = animatedVisibilityScope
        )
    }

    ArtworkLoader(
        artwork = artwork ?: R.drawable.albumcover,
        contentDescription = "Album artwork",
        modifier = modifier
            .size(360.dp)
            .then(sharedModifier)
            .clip(RoundedCornerShape(percent = artworkCornerPercent))
    )
}