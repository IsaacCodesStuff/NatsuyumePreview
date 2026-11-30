package ics.natsuyume.ui.screens.home.sections

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import ics.natsuyume.R
import androidx.compose.material3.carousel.CarouselState
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import ics.natsuyume.ui.screens.home.widgets.MediaCard
import ics.natsuyume.ui.screens.home.widgets.SharedMetadataItem
import ics.natsuyume.ui.screens.universal.detail.model.Artist
import ics.natsuyume.ui.transitions.DetailSharedKeys

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ArtistsSection(
    carouselState: CarouselState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onArtistClick: (Artist) -> Unit
) {
    val artists = listOf(
        Artist(
            id = "inori_minase",
            name = "水瀬いのり",
            albumCount = 20,
            artwork = R.drawable.inorin
        ),
        Artist(
            id = "rie_takahashi",
            name = "高橋李依",
            albumCount = 4,
            artwork = R.drawable.inorin
        ),
        Artist(
            id = "michael_jackson",
            name = "Michael Jackson",
            albumCount = 8,
            artwork = R.drawable.inorin
        )
    )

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
                text = "Artists",
                style = MaterialTheme.typography.titleLarge
            )

            IconButton(
                onClick = {
                }
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_arrow_forward_24),
                    contentDescription = "See all artists"
                )
            }
        }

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
                val artist = artists[index]
                val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)

                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .maskClip(cardShape),
                    shape = cardShape,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    MediaCard(
                        title = artist.title,
                        subtitle = artist.subtitle,
                        sharedMetadata = artist.metadata.map {
                            SharedMetadataItem(
                                text = it.text,
                                sharedContentKey = DetailSharedKeys.metadata(artist, it.key)
                            )
                        },
                        artwork = artist.artwork,
                        onClick = {
                            onArtistClick(artist)
                        },
                        onPlayClick = {
                        },
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        sharedContentKey = DetailSharedKeys.artwork(artist),
                        titleSharedKey = DetailSharedKeys.title(artist),
                        subtitleSharedKey = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}