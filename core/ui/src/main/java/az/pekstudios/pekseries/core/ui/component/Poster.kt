package az.pekstudios.pekseries.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** A show's poster, grey until the image is there. [modifier] gives the size, the image is cut to fill it. */
@Composable
fun Poster(url: String?, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentScale = ContentScale.Crop,
    )
}

@Preview
@Composable
internal fun PosterPreview() = PreviewScreen {
    Poster(url = "https://example.com/poster.jpg", modifier = Modifier.size(110.dp, 160.dp))
    Poster(url = null, modifier = Modifier.size(60.dp, 80.dp))
}
