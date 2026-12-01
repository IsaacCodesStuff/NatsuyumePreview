package ics.natsuyume.ui.screens.universal.detail

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ics.natsuyume.R
import ics.natsuyume.core.CoreTrack
import ics.natsuyume.core.NatsuyumeEngineManager
import ics.natsuyume.ui.artwork.ArtworkCache
import ics.natsuyume.ui.screens.universal.detail.model.Album
import ics.natsuyume.ui.screens.universal.detail.model.Artist
import ics.natsuyume.ui.screens.universal.detail.model.DetailContent
import ics.natsuyume.ui.screens.universal.detail.model.Playlist
import ics.natsuyume.ui.screens.universal.detail.model.formatAlbumDuration
import ics.natsuyume.ui.screens.universal.detail.widgets.AlbumTrack
import ics.natsuyume.ui.screens.universal.detail.widgets.DetailActions
import ics.natsuyume.ui.screens.universal.detail.widgets.DetailArtwork
import ics.natsuyume.ui.screens.universal.detail.widgets.DetailBottomSheet
import ics.natsuyume.ui.screens.universal.detail.widgets.DetailHeader
import ics.natsuyume.ui.screens.universal.detail.widgets.DetailInformation
import ics.natsuyume.ui.screens.universal.detail.widgets.TrackItem
import ics.natsuyume.ui.transitions.DetailSharedKeys
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val glowTracks = listOf(
    AlbumTrack(1, "sunrise glow (overture)", "水瀬いのり", "1:11", R.drawable.glow),
    AlbumTrack(2, "僕らだけの鼓動", "水瀬いのり", "4:04", R.drawable.glow),
    AlbumTrack(3, "We Are The Music", "水瀬いのり", "4:01", R.drawable.glow),
    AlbumTrack(4, "風色Letter", "水瀬いのり", "4:38", R.drawable.glow),
    AlbumTrack(5, "Starlight Museum", "水瀬いのり", "5:04", R.drawable.glow),
    AlbumTrack(6, "Melty night", "水瀬いのり", "4:33", R.drawable.glow),
    AlbumTrack(7, "ココロソマリ", "水瀬いのり", "4:50", R.drawable.glow),
    AlbumTrack(8, "八月のスーベニア", "水瀬いのり", "5:11", R.drawable.glow),
    AlbumTrack(9, "HELLO HORIZON", "水瀬いのり", "5:08", R.drawable.glow),
    AlbumTrack(10, "REAL-EYES", "水瀬いのり", "4:09", R.drawable.glow),
    AlbumTrack(11, "パレオトピア", "水瀬いのり", "3:14", R.drawable.glow),
    AlbumTrack(12, "心つかまえて", "水瀬いのり", "4:35", R.drawable.glow),
    AlbumTrack(13, "僕らは今", "水瀬いのり", "6:27", R.drawable.glow),
    AlbumTrack(14, "glow", "水瀬いのり", "5:14", R.drawable.glow)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalDetailScreen(
    content: DetailContent,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    albumTransitionState: SeekableTransitionState<Boolean>,
    onBack: () -> Unit,
    tracks: List<CoreTrack>? = null,
    onTrackClick: (Int) -> Unit = {},
    onPlay: () -> Unit = {},
    onShuffle: () -> Unit = {},
    renderOverlay: Boolean = true,
    modifier: Modifier = Modifier
) {
    val currentTrack by NatsuyumeEngineManager.currentTrack.collectAsState()
    val isEnginePlaying by NatsuyumeEngineManager.isPlaying.collectAsState()
    var loadedDetailArtwork by remember(content.id, content.artwork) {
        mutableStateOf(
            content.artwork ?: if (content is Album) {
                ArtworkCache.peekAlbumArtwork(content.title)
            } else {
                null
            }
        )
    }
    LaunchedEffect(content.id, content.artwork) {
        if (loadedDetailArtwork == null && content is Album) {
            loadedDetailArtwork = ArtworkCache.getAlbumArtwork(content.title)
        }
    }
    val resolvedArtwork = loadedDetailArtwork ?: when (content) {
        is Artist -> R.drawable.inorin
        is Album, is Playlist -> R.drawable.albumcover
    }
    val bottomSheetState = rememberBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        enabledValues = setOf(
            SheetValue.PartiallyExpanded,
            SheetValue.Expanded
        )
    )

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = bottomSheetState
    )

    var currentTrackNumber by remember {
        mutableIntStateOf(2)
    }

    var dragDistanceX by remember {
        mutableFloatStateOf(0f)
    }

    var isDragging by remember {
        mutableStateOf(false)
    }

    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(albumTransitionState) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        if (dragAmount > 0f || dragDistanceX > 0f) {
                            change.consume()

                            if (!isDragging) {
                                isDragging = true
                            }

                            dragDistanceX = (dragDistanceX + dragAmount)
                                .coerceAtLeast(0f)

                            val progress = (
                                    dragDistanceX / size.width
                                    ).coerceIn(0f, 1f)

                            scope.launch {
                                albumTransitionState.seekTo(
                                    fraction = progress,
                                    targetState = false
                                )
                            }
                        }
                    },
                    onDragEnd = {
                        if (!isDragging) return@detectHorizontalDragGestures

                        isDragging = false

                        val dismissalThreshold = size.width * 0.25f
                        val shouldDismiss = dragDistanceX >= dismissalThreshold

                        dragDistanceX = 0f

                        scope.launch {
                            albumTransitionState.animateTo(
                                targetState = !shouldDismiss,
                                animationSpec = tween(300)
                            )

                            if (shouldDismiss) {
                                onBack()
                            }
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragDistanceX = 0f

                        scope.launch {
                            albumTransitionState.animateTo(
                                targetState = true,
                                animationSpec = tween(300)
                            )
                        }
                    }
                )
            }
    ) {
        val density = LocalDensity.current

        val layoutHeightPx = with(density) {
            maxHeight.toPx()
        }

        val expandedTopPx = with(density) {
            112.dp.toPx()
        }

        val partialTopPx = layoutHeightPx - with(density) {
            460.dp.toPx()
        }

        var sheetExpansionFraction by remember {
            mutableFloatStateOf(0f)
        }

        LaunchedEffect(bottomSheetState, partialTopPx, expandedTopPx) {
            snapshotFlow {
                try {
                    bottomSheetState.requireOffset()
                } catch (_: IllegalStateException) {
                    null
                }
            }.filterNotNull().collect { offset ->
                val travelDistance = partialTopPx - expandedTopPx

                sheetExpansionFraction = if (travelDistance > 0f) {
                    ((partialTopPx - offset) / travelDistance)
                        .coerceIn(0f, 1f)
                } else {
                    0f
                }
            }
        }

        BottomSheetScaffold(
            modifier = Modifier.fillMaxSize(),
            scaffoldState = scaffoldState,
            sheetPeekHeight = 460.dp,
            sheetDragHandle = null,
            sheetContainerColor = Color.Transparent,
            sheetContent = {
                BoxWithConstraints {
                    DetailBottomSheet(
                        modifier = Modifier.height(maxHeight - 112.dp),
                        animatedVisibilityScope = animatedVisibilityScope
                    ) {

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 12.dp,
                                bottom = 120.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (tracks != null) {
                                itemsIndexed(
                                    items = tracks,
                                    key = { _, track -> track.path }
                                ) { index, coreTrack ->
                                    val displayTitle = coreTrack.title.ifBlank {
                                        coreTrack.path.substringAfterLast('/')
                                    }
                                    val displayArtist = coreTrack.artist.ifBlank {
                                        "Unknown Artist"
                                    }
                                    val isCurrent = currentTrack?.path == coreTrack.path
                                    var trackArtwork by remember(coreTrack.path) {
                                        mutableStateOf<Any?>(
                                            ArtworkCache.peekTrackArtwork(coreTrack.path)
                                        )
                                    }
                                    LaunchedEffect(coreTrack.path) {
                                        if (trackArtwork == null) {
                                            trackArtwork = ArtworkCache.getTrackArtwork(coreTrack.path)
                                        }
                                    }

                                    TrackItem(
                                        track = AlbumTrack(
                                            number = null,
                                            title = displayTitle,
                                            artist = displayArtist,
                                            duration = formatAlbumDuration(coreTrack.duration),
                                            artwork = trackArtwork
                                        ),
                                        isCurrentTrack = isCurrent,
                                        isPlaying = isCurrent && isEnginePlaying,
                                        onClick = { onTrackClick(index) }
                                    )
                                }
                            } else {
                                items(glowTracks) { track ->
                                    TrackItem(
                                        track = track,
                                        isCurrentTrack = currentTrackNumber == track.number,
                                        isPlaying = false,
                                        onClick = {
                                            track.number?.let { currentTrackNumber = it }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = -expandedTopPx * sheetExpansionFraction
                        },
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {


                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(480.dp)
                    ) {
                        DetailArtwork(
                            artwork = resolvedArtwork,
                            title = content.title,
                            sharedContentKey = DetailSharedKeys.artwork(content),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier.fillMaxSize()
                        )

                        Row(
                            modifier = with(sharedTransitionScope) {
                                Modifier
                                    .renderInSharedTransitionScopeOverlay(
                                        renderInOverlay = { renderOverlay },
                                        zIndexInOverlay = 2f
                                    )
                            }
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp)
                                .graphicsLayer {
                                    alpha = (1f - (sheetExpansionFraction * 1.5f)).coerceIn(0f, 1f)
                                },
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            DetailInformation(
                                title = content.title,
                                subtitle = content.subtitle,
                                metadata = content.metadata,
                                titleAlpha = 1f,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                titleSharedKey = DetailSharedKeys.title(content),
                                subtitleSharedKey = if (content.subtitle != null) DetailSharedKeys.subtitle(content) else null,
                                metadataSharedKey = { DetailSharedKeys.metadata(content, it.key) },
                                modifier = Modifier.weight(1f)
                            )

                            DetailActions(
                                onPlay = onPlay,
                                onShuffle = onShuffle,
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        }
                    }
                }

                DetailHeader(
                    title = content.title,
                    onBack = onBack,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    expandedFraction = sheetExpansionFraction,
                    renderOverlay = renderOverlay,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        val gradientHeight = 160.dp
        val gradientHeightPx = with(density) {
            gradientHeight.toPx()
        }

        val cornerExtension = 32.dp
        val sheetSlideDistancePx = (layoutHeightPx - expandedTopPx).roundToInt()

        val gradientColor = MaterialTheme.colorScheme.surfaceContainer

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .graphicsLayer {
                    val sheetOffset = try {
                        bottomSheetState.requireOffset()
                    } catch (_: IllegalStateException) {
                        partialTopPx
                    }

                    translationY = sheetOffset - gradientHeightPx
                }
                .fillMaxWidth()
                .height(gradientHeight + cornerExtension)
                .then(
                    with(sharedTransitionScope) {
                        Modifier.renderInSharedTransitionScopeOverlay(
                            renderInOverlay = { renderOverlay && isTransitionActive },
                            zIndexInOverlay = 1f
                        )
                    }
                )
                .then(
                    with(animatedVisibilityScope) {
                        Modifier.animateEnterExit(
                            enter = fadeIn(
                                animationSpec = tween(
                                    durationMillis = 450,
                                    delayMillis = 180
                                )
                            ) + slideInVertically(
                                animationSpec = tween(
                                    durationMillis = 450,
                                    delayMillis = 180
                                ),
                                initialOffsetY = { sheetSlideDistancePx }
                            ),
                            exit = fadeOut(
                                animationSpec = tween(durationMillis = 250)
                            ) + slideOutVertically(
                                animationSpec = tween(durationMillis = 250),
                                targetOffsetY = { sheetSlideDistancePx }
                            )
                        )
                    }
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Full-width 160dp gradient terminating at the sheet's top edge.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gradientHeight)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    1.0f to gradientColor
                                )
                            )
                        )
                )

                // 32dp extension masked outside the sheet's 28dp rounded top corners.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cornerExtension)
                        .drawBehind {
                            val cornerPx = 28.dp.toPx()
                            val overlapPx = 0.75f
                            val adjustedCornerPx = (cornerPx - overlapPx).coerceAtLeast(0f)
                            val fullRect = Path().apply {
                                addRect(Rect(0f, -overlapPx, size.width, size.height))
                            }
                            val sheetTop = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = overlapPx,
                                        top = overlapPx,
                                        right = size.width - overlapPx,
                                        bottom = size.height + cornerPx,
                                        topLeftCornerRadius = CornerRadius(
                                            adjustedCornerPx,
                                            adjustedCornerPx
                                        ),
                                        topRightCornerRadius = CornerRadius(
                                            adjustedCornerPx,
                                            adjustedCornerPx
                                        )
                                    )
                                )
                            }
                            val spandrels = Path.combine(
                                PathOperation.Difference,
                                fullRect,
                                sheetTop
                            )
                            drawPath(spandrels, color = gradientColor)
                        }
                )
            }
        }
    }
}