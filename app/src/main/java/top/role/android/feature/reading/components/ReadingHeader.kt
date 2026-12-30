package top.role.android.feature.reading.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

import coil3.compose.AsyncImage

import top.role.android.core.model.content.MobileDocInfo
import top.role.android.core.model.content.MobileDocSpaceRef

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography

/**
 * Doc 阅读页 Header。
 *
 * 标题及简介使用 Doc 阅读排版。
 * 发布空间信息使用 App UI 样式。
 */
@Composable
fun ReadingHeader(
    doc: MobileDocInfo,
    space: MobileDocSpaceRef?,
    modifier: Modifier = Modifier,
    onSpaceClick: (() -> Unit)? = null,
) {
    val typography = LocalDocReadingTypography.current

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {

        // Title

        Text(
            text = doc.title,
            style = typography.documentTitle,
        )

        // Description

        doc.description
            ?.takeIf { it.isNotBlank() }
            ?.let { description ->

                Text(
                    text = description,

                    modifier = Modifier.padding(
                        top = DocReaderStyle
                            .documentDescriptionTopSpacing,
                    ),

                    style = typography.documentDescription,
                )
            }

        // Published Space

        space?.let {

            ReadingSpaceRow(
                space = it,

                modifier = Modifier.padding(
                    top = DocReaderStyle
                        .documentMetaTopSpacing,
                ),

                onClick = onSpaceClick,
            )
        }
    }
}

// Space Identity

@Composable
private fun ReadingSpaceRow(
    space: MobileDocSpaceRef,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
) {
    val spaceName = space.name
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?: return

    Surface(
        modifier = modifier.fillMaxWidth(),

        shape = MaterialTheme.shapes.medium,

        color = MaterialTheme.colorScheme
            .surfaceContainerLow,

        onClick = {
            onClick?.invoke()
        },

        enabled = onClick != null,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 10.dp,
            ),

            verticalAlignment = Alignment.CenterVertically,
        ) {

            ReadingSpaceAvatar(
                name = spaceName,
                avatarUrl = space.avatarUrl,
            )

            Spacer(
                modifier = Modifier.width(10.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = spaceName,

                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,

                    color = MaterialTheme.colorScheme.onSurface,

                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                space.number?.let { number ->

                    Text(
                        text = "#${number.toLong()}",

                        modifier = Modifier.padding(top = 2.dp),

                        style = MaterialTheme.typography.labelSmall,

                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            if (onClick != null) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

// Space Avatar

@Composable
private fun ReadingSpaceAvatar(
    name: String,
    avatarUrl: String?,
) {
    val shape = RoundedCornerShape(8.dp)

    val imageUrl = avatarUrl
        ?.takeIf { it.isNotBlank() }

    if (imageUrl != null) {

        AsyncImage(
            model = imageUrl,
            contentDescription = name,

            modifier = Modifier
                .size(36.dp)
                .clip(shape),

            contentScale = ContentScale.Crop,
        )

    } else {

        Surface(
            modifier = Modifier.size(36.dp),

            shape = shape,

            color = MaterialTheme.colorScheme
                .surfaceContainerHigh,
        ) {
            Box(
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = name
                        .firstOrNull()
                        ?.uppercase() ?: "S",

                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,

                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}