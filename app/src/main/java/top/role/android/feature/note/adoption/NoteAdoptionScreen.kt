package top.role.android.feature.note.adoption

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import top.role.android.core.database.note.entity.LocalNoteEntity
import top.role.android.core.database.note.repository.LocalNoteRepository

@Composable
fun NoteAdoptionScreen(
    guestRoomId: String,
    targetRoomId: String,
    repository: LocalNoteRepository,
    onBack: () -> Unit,
) {
    val viewModel: NoteAdoptionViewModel = viewModel(
        key = "note-adoption:$guestRoomId:$targetRoomId",
        factory = NoteAdoptionViewModelFactory(
            guestRoomId = guestRoomId,
            targetRoomId = targetRoomId,
            repository = repository,
        ),
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                )
            }

            Text(
                text = "认领本地记录",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Description
        Text(
            text = "将此前在本机以访客身份创建的记录，归入当前登录账户。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                top = 8.dp,
                bottom = 20.dp,
            ),
        )

        HorizontalDivider()

        when {
            state.loading -> {
                LoadingContent(
                    modifier = Modifier.weight(1f),
                )
            }

            state.notes.isEmpty() -> {
                EmptyContent(
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "待认领记录（${state.notes.size}）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = state.notes,
                            key = { it.localNoteId },
                        ) { note ->
                            AdoptionNoteRow(
                                note = note,
                                isClaiming =
                                    state.claimingNoteId == note.localNoteId,
                                enabled = !state.isClaiming &&
                                        state.dayConflict == null,
                                onClaim = {
                                    viewModel.claimNote(note)
                                },
                            )
                        }
                    }
                }
            }
        }

        // Feedback
        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }

        state.successMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }

        // Footer
        if (state.claimedCount > 0) {
            Text(
                text = "本次已成功认领 ${state.claimedCount} 条记录",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            )
        }
    }

    // onlyDay Conflict
    state.dayConflict?.let { conflict ->
        AlertDialog(
            onDismissRequest = {
                viewModel.cancelDayConflict()
            },
            title = {
                Text("同一天已有日记")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "目标记录库中已经存在 ${conflict.guestNote.dayKey} 的日记。一天只能保留一条专属日记，请选择将哪一条降级为普通记录。",
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    HorizontalDivider()

                    Text(
                        text = "访客记录",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = conflict.guestNote.displayTitle(),
                        fontWeight = FontWeight.Medium,
                    )

                    OutlinedButton(
                        onClick = {
                            viewModel.confirmDayConflict(
                                conflict.guestNote.localNoteId,
                            )
                        },
                        enabled = !state.isClaiming,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("降级访客记录，保留原日记")
                    }

                    HorizontalDivider()

                    Text(
                        text = "已有记录",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = conflict.targetNote.displayTitle(),
                        fontWeight = FontWeight.Medium,
                    )

                    Button(
                        onClick = {
                            viewModel.confirmDayConflict(
                                conflict.targetNote.localNoteId,
                            )
                        },
                        enabled = !state.isClaiming,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("降级已有日记，认领访客记录")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.cancelDayConflict()
                    },
                    enabled = !state.isClaiming,
                ) {
                    Text("暂不认领")
                }
            },
        )
    }
}

// MARK: - Note Row

@Composable
private fun AdoptionNoteRow(
    note: LocalNoteEntity,
    isClaiming: Boolean,
    enabled: Boolean,
    onClaim: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = note.displayTitle(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (note.text.isNotBlank()) {
                Text(
                    text = note.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            note.dayKey?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onClaim,
                    enabled = enabled,
                ) {
                    if (isClaiming) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }

                    Text(
                        text = if (isClaiming) {
                            "正在认领..."
                        } else {
                            "认领"
                        },
                    )
                }
            }
        }
    }
}

// MARK: - Loading

@Composable
private fun LoadingContent(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
    }
}

// MARK: - Empty

@Composable
private fun EmptyContent(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = "暂无待认领记录",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 12.dp),
        )

        Text(
            text = "本机没有待认领的访客记录。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// MARK: - Helpers

private fun LocalNoteEntity.displayTitle(): String {
    return title
        .takeIf { it.isNotBlank() }
        ?: text
            .takeIf { it.isNotBlank() }
            ?.take(40)
        ?: "无标题"
}