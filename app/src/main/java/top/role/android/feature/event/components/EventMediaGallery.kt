package top.role.android.feature.event.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

import top.role.android.core.data.image.ImageRepository
import top.role.android.core.model.image.MobileImageVariantKind
import top.role.android.core.model.space.MobileSpaceEventMedia

@Composable
fun EventMediaGallery(
    images: List<MobileSpaceEventMedia>,
    imageRepository: ImageRepository,
    modifier: Modifier = Modifier,
) {
    if (images.isEmpty()) return

    val firstImage = images.first()
    val remainingImages = images.drop(1)

    Column(
        modifier = modifier.fillMaxWidth(),

        verticalArrangement =
            Arrangement.spacedBy(12.dp),
    ) {

        // 首张大图

        EventMediaImage(
            imageId = firstImage.imageId,
            imageRepository = imageRepository,

            kind = MobileImageVariantKind.Card,

            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),

            contentScale = ContentScale.Crop,
        )

        // 其余缩略图

        if (remainingImages.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.spacedBy(10.dp),
            ) {
                items(remainingImages) { image ->
                    EventMediaImage(
                        imageId = image.imageId,
                        imageRepository = imageRepository,

                        kind = MobileImageVariantKind.Thumb,

                        modifier = Modifier.size(104.dp),

                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
    }
}