package top.role.android.feature.reading.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

import coil3.compose.AsyncImage

import top.role.android.core.model.content.MobileDocInfo
import top.role.android.core.model.content.MobileDocSpaceRef
import top.role.android.core.model.content.MobileProfileRef

import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.LocalDocReadingTypography

// MARK: - Document Header

/**
 * Doc 阅读页 Header。
 *
 * 文章标题及简介使用 Doc 阅读排版。
 * 作者、空间等业务信息使用 App UI 样式。
 */
@Composable
fun ReadingHeader(
    doc: MobileDocInfo,
    author: MobileProfileRef?,
    space: MobileDocSpaceRef?,
    modifier: Modifier = Modifier,
    onAuthorClick: (() -> Unit)? = null,
    onSpaceClick: (() -> Unit)? = null,
) {

    val typography = LocalDocReadingTypography.current

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {

        // MARK: - Title

        Text(
            text = doc.title,

            style = typography.documentTitle,
        )

        // MARK: - Description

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

        // MARK: - Meta

        if (
            author != null ||
            space != null
        ) {

            ReadingMetaRow(
                author = author,

                space = space,

                modifier = Modifier.padding(
                    top = DocReaderStyle
                        .documentMetaTopSpacing,
                ),

                onAuthorClick = onAuthorClick,

                onSpaceClick = onSpaceClick,
            )
        }
    }
}

// MARK: - Document Meta

@Composable
private fun ReadingMetaRow(
    author: MobileProfileRef?,
    space: MobileDocSpaceRef?,
    modifier: Modifier = Modifier,
    onAuthorClick: (() -> Unit)?,
    onSpaceClick: (() -> Unit)?,
) {

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {

        // Author

        author?.let {

            ReadingAuthorRow(
                author = it,

                onClick = onAuthorClick,
            )
        }

        // Space

        space
            ?.name
            ?.takeIf { it.isNotBlank() }
            ?.let { spaceName ->

                Surface(
                    modifier = Modifier.padding(
                        top = if (author != null) {

                            DocReaderStyle.spaceTopSpacing

                        } else {

                            0.dp
                        },
                    ),

                    shape = MaterialTheme.shapes.small,

                    color = MaterialTheme.colorScheme
                        .surfaceContainerLow,

                    onClick = {
                        onSpaceClick?.invoke()
                    },

                    enabled = onSpaceClick != null,
                ) {

                    Text(
                        text = buildString {

                            append("来自 ")

                            append(spaceName)

                            space.number?.let { number ->

                                append(
                                    "  #${number.toInt()}"
                                )
                            }
                        },

                        modifier = Modifier.padding(
                            horizontal =
                                DocReaderStyle
                                    .spaceHorizontalPadding,

                            vertical =
                                DocReaderStyle
                                    .spaceVerticalPadding,
                        ),

                        style = MaterialTheme.typography
                            .labelMedium,

                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
    }
}

// MARK: - Author

@Composable
private fun ReadingAuthorRow(
    author: MobileProfileRef,
    onClick: (() -> Unit)?,
) {

    Surface(
        color = Color.Transparent,

        onClick = {
            onClick?.invoke()
        },

        enabled = onClick != null,
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {

            // Avatar

            ReadingAuthorAvatar(
                author = author,
            )

            Spacer(
                modifier = Modifier.width(
                    DocReaderStyle.authorAvatarSpacing,
                ),
            )

            // Author Info

            Column(
                modifier = Modifier.weight(1f),
            ) {

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically,
                ) {

                    Text(
                        text = author.name,

                        style = MaterialTheme.typography
                            .labelLarge,

                        color = MaterialTheme.colorScheme
                            .onSurface,
                    )

                    author.number?.let { number ->

                        Text(
                            text = "#${number.toInt()}",

                            modifier = Modifier.padding(
                                start = DocReaderStyle
                                    .authorNumberSpacing,
                            ),

                            style = MaterialTheme.typography
                                .labelSmall,

                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }

                author.subtitle
                    ?.takeIf { it.isNotBlank() }
                    ?.let { subtitle ->

                        Text(
                            text = subtitle,

                            modifier = Modifier.padding(
                                top = DocReaderStyle
                                    .authorSubtitleSpacing,
                            ),

                            style = MaterialTheme.typography
                                .bodySmall,

                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,

                            maxLines = DocReaderStyle
                                .authorSubtitleMaxLines,
                        )
                    }
            }
        }
    }
}

// MARK: - Author Avatar

@Composable
private fun ReadingAuthorAvatar(
    author: MobileProfileRef,
) {

    val avatarUrl = author.avatarUrl
        ?.takeIf { it.isNotBlank() }

    if (avatarUrl != null) {

        AsyncImage(
            model = avatarUrl,

            contentDescription = author.name,

            modifier = Modifier
                .size(
                    DocReaderStyle.authorAvatarSize,
                )
                .clip(CircleShape),

            contentScale = ContentScale.Crop,
        )

    } else {

        Surface(
            modifier = Modifier.size(
                DocReaderStyle.authorAvatarSize,
            ),

            shape = CircleShape,

            color = MaterialTheme.colorScheme
                .surfaceContainerHigh,
        ) {

            Box(
                contentAlignment = Alignment.Center,
            ) {

                Text(
                    text = author.name
                        .firstOrNull()
                        ?.uppercase()
                        ?: "U",

                    style = MaterialTheme.typography
                        .labelLarge,

                    color = MaterialTheme.colorScheme
                        .onSurface,
                )
            }
        }
    }
}