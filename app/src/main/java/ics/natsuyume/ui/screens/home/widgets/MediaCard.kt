package ics.natsuyume.ui.screens.home.widgets

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import ics.natsuyume.R
import ics.natsuyume.ui.artwork.ArtworkLoader
import ics.natsuyume.ui.components.TranslucentPanel

data class SharedMetadataItem(
    val text: String,
    val sharedContentKey: String
)

@Composable
fun MediaCard(
    title: String,
    subtitle: String? = null,
    artwork: Any?,
    @DrawableRes fallbackArtwork: Int = R.drawable.albumcover,
    metadata: String? = null,
    sharedMetadata: List<SharedMetadataItem> = emptyList(),
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedContentKey: String? = null,
    titleSharedKey: String? = null,
    subtitleSharedKey: String? = null,
    modifier: Modifier = Modifier
) {
    val artworkCornerDp = animatedVisibilityScope
        ?.transition
        ?.animateDp(label = "albumArtworkCorner") { state ->
            when (state) {
                EnterExitState.Visible -> 24.dp
                else -> 0.dp
            }
        }
        ?.value ?: 24.dp

    val artworkModifier = if (
        sharedTransitionScope != null &&
        animatedVisibilityScope != null &&
        sharedContentKey != null
    ) {
        with(sharedTransitionScope) {
            val sharedContentState = rememberSharedContentState(key = sharedContentKey)
            Modifier
                .fillMaxSize()
                .sharedElement(
                    sharedContentState = sharedContentState,
                    animatedVisibilityScope = animatedVisibilityScope
                )
                .clip(RoundedCornerShape(artworkCornerDp))
        }
    } else {
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
    }

    val titleSharedModifier =
        if (
            sharedTransitionScope != null &&
            animatedVisibilityScope != null &&
            titleSharedKey != null
        ) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(
                        titleSharedKey
                    ),
                    animatedVisibilityScope = animatedVisibilityScope,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                    zIndexInOverlay = 2f
                )
            }
        } else Modifier

    val subtitleSharedModifier =
        if (
            sharedTransitionScope != null &&
            animatedVisibilityScope != null &&
            subtitleSharedKey != null
        ) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(
                        subtitleSharedKey
                    ),
                    animatedVisibilityScope = animatedVisibilityScope,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                    zIndexInOverlay = 2f
                )
            }
        } else Modifier

    val playButtonModifier = if (animatedVisibilityScope != null) {
        with(animatedVisibilityScope) {
            Modifier.animateEnterExit(
                enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 350,
                        delayMillis = 150
                    )
                ),
                exit = fadeOut(
                    animationSpec = tween(
                        durationMillis = 200
                    )
                )
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            ArtworkLoader(
                artwork = artwork ?: fallbackArtwork,
                contentDescription = null,
                modifier = artworkModifier
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.35f to Color.Black.copy(alpha = 0.05f),
                                0.60f to Color.Black.copy(alpha = 0.20f),
                                0.80f to Color.Black.copy(alpha = 0.40f),
                                1.0f to Color.Black.copy(alpha = 0.55f)
                            )
                        )
                    )
            )
        }

        TranslucentPanel(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        modifier = titleSharedModifier,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            modifier = subtitleSharedModifier,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (sharedMetadata.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            sharedMetadata.forEachIndexed { index, item ->
                                if (index > 0) {
                                    Text(
                                        text = " · ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val sharedModifier =
                                    if (
                                        sharedTransitionScope != null &&
                                        animatedVisibilityScope != null
                                    ) {
                                        with(sharedTransitionScope) {
                                            Modifier.sharedBounds(
                                                sharedContentState = rememberSharedContentState(
                                                    item.sharedContentKey
                                                ),
                                                animatedVisibilityScope = animatedVisibilityScope,
                                                enter = fadeIn(),
                                                exit = fadeOut(),
                                                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                                zIndexInOverlay = 2f
                                            )
                                        }
                                    } else Modifier

                                Text(
                                    text = item.text,
                                    modifier = sharedModifier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (metadata != null) {
                        Text(
                            text = metadata,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    modifier = playButtonModifier,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    tonalElevation = 3.dp
                ) {
                    IconButton(
                        onClick = onPlayClick
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_play_arrow_24),
                            contentDescription = "Play",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}