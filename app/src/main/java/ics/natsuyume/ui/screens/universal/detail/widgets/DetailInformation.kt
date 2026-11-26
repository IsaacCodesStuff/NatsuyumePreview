package ics.natsuyume.ui.screens.universal.detail.widgets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ics.natsuyume.ui.screens.universal.detail.model.DetailMetadata

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailInformation(
    title: String,
    subtitle: String?,
    metadata: List<DetailMetadata>,
    description: String? = null,
    titleAlpha: Float = 1f,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    titleSharedKey: String? = null,
    subtitleSharedKey: String? = null,
    metadataSharedKey: ((DetailMetadata) -> String)? = null,
    modifier: Modifier = Modifier
) {
    val titleSharedModifier =
        if (
            sharedTransitionScope != null &&
            animatedVisibilityScope != null &&
            titleSharedKey != null
        ) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(titleSharedKey),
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
                    sharedContentState = rememberSharedContentState(subtitleSharedKey),
                    animatedVisibilityScope = animatedVisibilityScope,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                    zIndexInOverlay = 2f
                )
            }
        } else Modifier

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Text(
            text = title,
            modifier = titleSharedModifier.alpha(titleAlpha.coerceIn(0f, 1f)),
            fontSize = 44.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 56.sp
        )

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                modifier = subtitleSharedModifier,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 34.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (metadata.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                metadata.forEach { item ->
                    val sharedModifier =
                        if (
                            sharedTransitionScope != null &&
                            animatedVisibilityScope != null &&
                            metadataSharedKey != null
                        ) {
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(
                                        metadataSharedKey(item)
                                    ),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                    zIndexInOverlay = 2f
                                )
                            }
                        } else Modifier

                    Surface(
                        modifier = sharedModifier,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = item.text,
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 6.dp
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!description.isNullOrBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
