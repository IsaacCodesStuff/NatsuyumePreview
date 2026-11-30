package ics.natsuyume.ui.screens.universal.detail.widgets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun DetailBottomSheet(
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
    onTopPositioned: (Int) -> Unit = {},
    content: @Composable () -> Unit = {}
) {
    Surface(
        modifier = with(animatedVisibilityScope) {
            modifier
                .fillMaxWidth()
                .animateEnterExit(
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
                        initialOffsetY = { it }
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 250)
                    ) + slideOutVertically(
                        animationSpec = tween(durationMillis = 250),
                        targetOffsetY = { it }
                    )
                )
                .onGloballyPositioned { coordinates ->
                    onTopPositioned(
                        coordinates.positionInRoot().y.roundToInt()
                    )
                }
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}