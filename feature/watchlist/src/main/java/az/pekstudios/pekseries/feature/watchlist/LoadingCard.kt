package az.pekstudios.pekseries.feature.watchlist

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import az.pekstudios.pekseries.core.ui.component.PekCard
import az.pekstudios.pekseries.core.ui.theme.PekSeriesTheme

/** Keeps the place of a show card until the list is there. */
@Composable
internal fun LoadingCard() {
    PekCard {
        Box(modifier = Modifier.size(60.dp, 80.dp).clip(MaterialTheme.shapes.small).shimmer())
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LoadingLine(widthFraction = 0.7f)
            LoadingLine(widthFraction = 0.5f)
            LoadingLine(widthFraction = 0.4f)
        }
    }
}

@Composable
private fun LoadingLine(widthFraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(12.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .shimmer(),
    )
}

@Composable
private fun Modifier.shimmer(): Modifier {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val end by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1000, easing = LinearEasing)),
        label = "shimmer",
    )
    val gray = MaterialTheme.colorScheme.onSurfaceVariant
    val colors = remember(gray) { listOf(gray.copy(alpha = 0.3f), gray.copy(alpha = 0.15f), gray.copy(alpha = 0.3f)) }
    // Read while drawing: read any earlier, it would rebuild every placeholder on
    // each frame of the animation.
    return drawBehind {
        drawRect(Brush.linearGradient(colors, start = Offset(10f, 10f), end = Offset(end, end)))
    }
}

@Preview
@Composable
internal fun LoadingCardPreview() = PekSeriesTheme { Surface { LoadingCard() } }
