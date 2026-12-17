package top.role.android.feature.account.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage

// MARK: Screen

@Composable
fun ProfileEditScreen(
    viewModel: ProfileEditViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let(viewModel::selectAvatar)
    }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            onBack()
        }
    }

    BackHandler(enabled = state.saving) {
        // Prevent leaving during save.
    }

    ProfileEditContent(
        state = state,
        onDisplayNameChange = viewModel::updateDisplayName,
        onSelectAvatar = {
            imagePicker.launch(
                PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        },
        onResetAvatar = viewModel::resetAvatarSelection,
        onSave = viewModel::save,
        onBack = onBack,
    )
}

// MARK: Content

@Composable
private fun ProfileEditContent(
    state: ProfileEditUiState,
    onDisplayNameChange: (String) -> Unit,
    onSelectAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "编辑个人资料",
            style = MaterialTheme.typography.titleLarge,
        )

        Text(
            text = "修改你的名字和头像。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ProfileAvatarEditor(
            state = state,
            onSelectAvatar = onSelectAvatar,
            onResetAvatar = onResetAvatar,
        )

        OutlinedTextField(
            value = state.displayName,
            onValueChange = onDisplayNameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.saving && !state.saved,
            singleLine = true,
            label = { Text("名字") },
        )

        state.errorMessage
            ?.takeIf { it.isNotBlank() }
            ?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
            enabled = state.canSave,
        ) {
            if (state.saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Text("保存")
            }
        }

        TextButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.saving && !state.saved,
        ) {
            Text("取消")
        }
    }
}

// MARK: Avatar Editor

@Composable
private fun ProfileAvatarEditor(
    state: ProfileEditUiState,
    onSelectAvatar: () -> Unit,
    onResetAvatar: () -> Unit,
) {
    val avatarModel: Any? = state.selectedAvatarUri
        ?: state.avatarUrl.takeIf { it.isNotBlank() }

    val initial = state.displayName
        .trim()
        .firstOrNull()
        ?.uppercase()
        ?: "U"

    val enabled = !state.saving && !state.saved

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onSelectAvatar,
            enabled = enabled,
            modifier = Modifier.size(96.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            if (avatarModel != null) {
                AsyncImage(
                    model = avatarModel,
                    contentDescription = "个人头像",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onSelectAvatar,
                enabled = enabled,
            ) {
                Text("更换头像")
            }

            if (state.selectedAvatarUri != null) {
                TextButton(
                    onClick = onResetAvatar,
                    enabled = enabled,
                ) {
                    Text("撤销更换")
                }
            }
        }
    }
}