package top.role.android.feature.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import top.role.android.feature.reading.components.MobileRenderBlockView
import top.role.android.feature.reading.components.ReadingHeader
import top.role.android.core.preferences.DocReadingPreset
import top.role.android.ui.typography.DocReaderStyle
import top.role.android.ui.typography.DocReadingTypography
import top.role.android.ui.typography.LocalDocReadingTypography

@Composable
fun DocDetailScreen(
    docReadingPreset: DocReadingPreset,
    state: DocDetailUiState,
    onSpaceClick: (() -> Unit)? = null,
    engagementContent: (@Composable () -> Unit)? = null,
) {

    val detail = state.detail

    val errorMessage = state.errorMessage

    // MARK: - Reading Preset

    val typography = remember(docReadingPreset) {
        DocReadingTypography(
            preset = docReadingPreset,
        )
    }

    val listState = rememberLazyListState()

    // MARK: - Screen State

    when {

        state.isLoading -> {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        errorMessage != null -> {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = errorMessage,
                )
            }
        }

        detail == null -> {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "文档不存在或不可访问",
                )
            }
        }

        else -> {

            val doc = detail.doc
            val blocks = detail.renderDoc.blocks
            val charts = detail.charts

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
            ) {

                CompositionLocalProvider(
                    LocalDocReadingTypography provides typography,
                ) {

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),

                        contentPadding = PaddingValues(
                            start = DocReaderStyle.pageHorizontalPadding,
                            end = DocReaderStyle.pageHorizontalPadding,
                            top = DocReaderStyle.pageTopPadding,
                            bottom = DocReaderStyle.pageBottomPadding,
                        ),

                        verticalArrangement = Arrangement.spacedBy(
                            typography.blockSpacing,
                        ),
                    ) {

                        // MARK: - Document Header

                        item(
                            key = "doc-header:${doc.id}",
                        ) {

                            ReadingHeader(
                                doc = doc,
                                author = detail.author,
                                space = detail.space,

                                modifier = Modifier.padding(
                                    bottom = DocReaderStyle.documentHeaderBottomSpacing,
                                ),

                                onSpaceClick = onSpaceClick,
                            )
                        }

                        // MARK: - Document Blocks

                        items(
                            items = blocks,
                            key = { block ->
                                "doc-block:${doc.id}:${block.id}"
                            },
                        ) { block ->

                            MobileRenderBlockView(
                                block = block,
                                modifier = Modifier.fillMaxWidth(),
                                charts = charts,
                            )
                        }

                        // MARK: - Content Engagement

                        if (engagementContent != null) {

                            item(
                                key = "doc-engagement:${doc.id}",
                            ) {

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    engagementContent()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}