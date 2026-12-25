package az.pekstudios.pekseries.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/**
 * The signed-in person's round photo, or a figure if there is none.
 * [contentDescription] says what a tap does.
 */
@Composable
fun UserPhoto(url: String?, size: Dp, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size / 2),
            )
        }
    }
}

@Preview
@Composable
internal fun UserPhotoPreview() = PreviewScreen {
    val photo = "https://example.com/photo.jpg"
    UserPhoto(url = photo, size = 100.dp, contentDescription = "Change photo", onClick = {})
    UserPhoto(url = null, size = 100.dp, contentDescription = "Change photo", onClick = {})
    UserPhoto(url = photo, size = 40.dp, contentDescription = "Profile", onClick = {})
    UserPhoto(url = null, size = 40.dp, contentDescription = "Profile", onClick = {})
}
