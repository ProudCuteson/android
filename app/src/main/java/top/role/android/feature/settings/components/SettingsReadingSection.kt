package top.role.android.feature.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import top.role.android.core.preferences.DocReadingPreset
import top.role.android.feature.components.PageSection
import top.role.android.ui.typography.DocReadingTypography

// MARK: - Reading Section

@Composable
fun SettingsReadingSection(
    preset: DocReadingPreset,
    onPresetChange: (DocReadingPreset) -> Unit,
) {

    PageSection(
        title = "阅读",
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalArrangement = Arrangement.spacedBy(
                16.dp,
            ),
        ) {

            // MARK: - Header

            Row(
                verticalAlignment = Alignment.CenterVertically,

                horizontalArrangement =
                    Arrangement.spacedBy(12.dp),
            ) {

                Icon(
                    imageVector = Icons.Outlined.MenuBook,

                    contentDescription = null,

                    modifier = Modifier.size(24.dp),

                    tint = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )

                Text(
                    text = "文档排版",

                    style = MaterialTheme.typography
                        .titleMedium,

                    color = MaterialTheme.colorScheme
                        .onSurface,
                )
            }

            // MARK: - Preset Options

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),

                horizontalArrangement =
                    Arrangement.spacedBy(10.dp),
            ) {

                DocReadingPreset.entries.forEach { item ->

                    ReadingPresetOption(
                        preset = item,

                        selected = item == preset,

                        onClick = {
                            if (item != preset) {
                                onPresetChange(item)
                            }
                        },

                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // MARK: - Actual Typography Preview

            ReadingTypographyPreview(
                preset = preset,
            )

            // MARK: - Preset Description

            Text(
                text = preset.description,

                style = MaterialTheme.typography.bodySmall,

                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
            )

            Text(
                text = "仅应用于文档阅读，不影响其他功能的界面字号。",

                style = MaterialTheme.typography.labelSmall,

                color = MaterialTheme.colorScheme
                    .onSurfaceVariant,
            )
        }
    }
}

// MARK: - Preset Option

/**
 * 阅读预设的简化视觉示意。
 *
 * 这里只表达相对的字号和排版密度，
 * 不承担实际 Doc 排版职责。
 */
@Composable
private fun ReadingPresetOption(
    preset: DocReadingPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {

    val typography = remember(preset) {
        DocReadingTypography(preset)
    }

    val primary = MaterialTheme.colorScheme.primary

    val secondary = MaterialTheme.colorScheme
        .onSurfaceVariant

    val shape = RoundedCornerShape(10.dp)

    val borderColor = if (selected) {

        primary

    } else {

        MaterialTheme.colorScheme.outlineVariant
    }

    val sampleFontSize =
        24.sp * typography.fontScale

    val sampleLineHeight =
        4.dp * typography.fontScale

    val sampleLineSpacing =
        5.dp * typography.fontScale

    Column(
        modifier = modifier
            .clip(shape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(bottom = 4.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.spacedBy(
            8.dp,
        ),
    ) {

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .clip(shape)
                .background(
                    MaterialTheme.colorScheme
                        .surfaceContainerLowest,
                )
                .border(
                    width = if (selected) {
                        1.5.dp
                    } else {
                        1.dp
                    },
                    color = borderColor,
                    shape = shape,
                )
                .padding(10.dp),
        ) {

            Column(
                modifier = Modifier.fillMaxWidth(),

                verticalArrangement =
                    Arrangement.spacedBy(
                        sampleLineSpacing,
                    ),
            ) {

                Text(
                    text = "Aa",

                    style = MaterialTheme.typography
                        .titleLarge
                        .copy(
                            fontSize = sampleFontSize,

                            fontWeight = FontWeight.SemiBold,
                        ),

                    color = if (selected) {

                        primary

                    } else {

                        MaterialTheme.colorScheme.onSurface
                    },

                    maxLines = 1,

                    softWrap = false,
                )

                ReadingSampleLine(
                    widthFraction = 1f,

                    height = sampleLineHeight,

                    color = secondary.copy(alpha = 0.35f),
                )

                ReadingSampleLine(
                    widthFraction = 1f,

                    height = sampleLineHeight,

                    color = secondary.copy(alpha = 0.35f),
                )

                ReadingSampleLine(
                    widthFraction = 0.65f,

                    height = sampleLineHeight,

                    color = secondary.copy(alpha = 0.35f),
                )
            }

            if (selected) {

                Icon(
                    imageVector = Icons.Filled.CheckCircle,

                    contentDescription = null,

                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp),

                    tint = primary,
                )
            }
        }

        Text(
            text = preset.title,

            style = MaterialTheme.typography.labelLarge,

            fontWeight = if (selected) {

                FontWeight.SemiBold

            } else {

                FontWeight.Normal
            },

            color = if (selected) {

                primary

            } else {

                secondary
            },
        )
    }
}

// MARK: - Sample Line

@Composable
private fun ReadingSampleLine(
    widthFraction: Float,
    height: androidx.compose.ui.unit.Dp,
    color: Color,
) {

    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .background(
                color = color,

                shape = RoundedCornerShape(2.dp),
            ),
    )
}

// MARK: - Typography Preview

/**
 * 使用实际 Doc 阅读排版标准。
 *
 * 不建立额外的预览字号映射。
 */
@Composable
private fun ReadingTypographyPreview(
    preset: DocReadingPreset,
    modifier: Modifier = Modifier,
) {

    val typography = remember(preset) {
        DocReadingTypography(preset)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme
                    .surfaceContainerLowest,

                shape = RoundedCornerShape(12.dp),
            )
            .padding(14.dp),
    ) {

        Text(
            text = "排版预览",

            style = MaterialTheme.typography.labelSmall,

            color = MaterialTheme.colorScheme
                .onSurfaceVariant,

            modifier = Modifier.padding(
                bottom = 12.dp,
            ),
        )

        Text(
            text = "阅读与思考",

            style = typography.heading(2),
        )

        Text(
            text = "阅读不仅是获取信息的过程，也是我们理解世界、形成独立认识的一种方式。",

            modifier = Modifier.padding(
                top = typography.blockSpacing,
            ),

            style = typography.body,
        )
    }
}