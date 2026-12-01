package ics.natsuyume.ui.screens.home.sections

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ics.natsuyume.R
import androidx.compose.material3.carousel.CarouselState
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.ui.unit.sp
import ics.natsuyume.ui.artwork.ArtworkCache
import ics.natsuyume.ui.screens.home.widgets.MediaCard
import ics.natsuyume.ui.screens.home.widgets.SharedMetadataItem
import ics.natsuyume.ui.screens.universal.detail.model.Album
import ics.natsuyume.ui.transitions.DetailSharedKeys

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AlbumsSection(
    albums: List<Album>,
    carouselState: CarouselState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onAlbumClick: (Album) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Albums",
                style = MaterialTheme.typography.titleLarge
            )

            IconButton(
                onClick = {
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_arrow_forward_24),
                    contentDescription = "See all albums"
                )
            }
        }

        if (albums.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No albums discovered yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            BoxWithConstraints {
                val cardWidth = maxWidth * 0.85f

                HorizontalCenteredHeroCarousel(
                    state = carouselState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    preferredItemWidth = cardWidth,
                    itemSpacing = 8.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) { index ->
                    val album = albums.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
                    val cardShape = RoundedCornerShape(24.dp)

                    var albumArtwork by remember(album.id, album.artwork) {
                        mutableStateOf(
                            album.artwork ?: ArtworkCache.peekAlbumArtwork(album.title)
                        )
                    }
                    LaunchedEffect(album.id, album.artwork) {
                        if (albumArtwork == null) {
                            albumArtwork = ArtworkCache.getAlbumArtwork(album.title)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .maskClip(cardShape),
                        shape = cardShape,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        MediaCard(
                            title = album.title,
                            subtitle = album.subtitle,
                            sharedMetadata = album.metadata.map {
                                SharedMetadataItem(
                                    text = it.text,
                                    sharedContentKey = DetailSharedKeys.metadata(album, it.key)
                                )
                            },
                            artwork = albumArtwork,
                            onClick = {
                                onAlbumClick(album)
                            },
                            onPlayClick = {},
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            sharedContentKey = DetailSharedKeys.artwork(album),
                            titleSharedKey = DetailSharedKeys.title(album),
                            subtitleSharedKey = DetailSharedKeys.subtitle(album),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}