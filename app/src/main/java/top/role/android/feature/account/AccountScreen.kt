package top.role.android.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue

import kotlinx.coroutines.launch

import top.role.android.core.model.account.MobileAccountHome
import top.role.android.feature.account.components.AccountBasicInfoSection
import top.role.android.feature.account.components.AccountCreditsSection
import top.role.android.feature.account.components.AccountProfileSection
import top.role.android.feature.account.components.AccountNotificationSection
import top.role.android.feature.account.components.AccountSecuritySection

@Composable
fun AccountScreen(
    viewModel: AccountViewModel?,
    remoteAuthenticated: Boolean,

    onRestoreAuth: suspend () -> Boolean,

    onOpenCredits: () -> Unit,
    onOpenPassword: () -> Unit,
    onOpenProfile: () -> Unit,
    onReSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val uiState = viewModel
        ?.uiState
        ?.collectAsStateWithLifecycle()
        ?.value

    val scope = rememberCoroutineScope()

    var retrying by remember {
        mutableStateOf(false)
    }

    AccountScreenContent(
        uiState = uiState,
        remoteAuthenticated = remoteAuthenticated,

        onRetry = {
            if (!retrying) {
                scope.launch {
                    retrying = true

                    try {
                        // 1. 先恢复 App 认证
                        val restored = onRestoreAuth()

                        // 2. 认证恢复后重新订阅账户
                        if (restored) {
                            viewModel?.retry()
                        }

                    } finally {
                        retrying = false
                    }
                }
            }
        },

        retrying = retrying,

        onOpenCredits = onOpenCredits,
        onOpenPassword = onOpenPassword,
        onOpenProfile = onOpenProfile,
        onReSignIn = onReSignIn,
        onSignOut = onSignOut,
    )
}

@Composable
private fun AccountScreenContent(
    uiState: AccountUiState?,
    remoteAuthenticated: Boolean,
    retrying: Boolean,
    onRetry: () -> Unit,
    onOpenCredits: () -> Unit,
    onOpenPassword: () -> Unit,
    onOpenProfile: () -> Unit,
    onReSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val account = if (remoteAuthenticated) {
        uiState?.account
    } else {
        null
    }

    when {
        !remoteAuthenticated -> {
            AccountFallbackContent(
                title = "当前未登录",
                message = "登录后可查看账户信息、积分及使用在线服务。本地笔记仍可正常使用。",
                actionLabel = "登录账户",
                onAction = onReSignIn,
            )
        }

        account != null -> {
            AccountContent(
                account = account,
                onOpenCredits = onOpenCredits,
                onOpenPassword = onOpenPassword,
                onSignOut = onSignOut,
                onOpenProfile = onOpenProfile,
            )
        }

        else -> {
            val loading = retrying || uiState == null || uiState.loading

            AccountFallbackContent(
                title = if (loading) {
                    "正在加载账户信息"
                } else {
                    "无法加载账户"
                },
                message = if (loading) {
                    "正在获取您的账户资料…"
                } else {
                    uiState.errorMessage ?: "账户信息暂时不可用。"
                },
                loading = loading,

                actionLabel = if (loading) null else "重试",
                onAction = if (loading) null else onRetry,

                secondaryActionLabel =
                    if (loading) null else "重新登录",

                onSecondaryAction =
                    if (loading) null else onReSignIn,
            )
        }
    }
}

@Composable
private fun AccountFallbackContent(
    title: String,
    message: String,
    loading: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,

    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement =
                    Arrangement.spacedBy(12.dp),
            ) {
                if (loading) {
                    CircularProgressIndicator()
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (
                    actionLabel != null &&
                    onAction != null
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onAction,
                        ) {
                            Text(actionLabel)
                        }

                        if (
                            secondaryActionLabel != null &&
                            onSecondaryAction != null
                        ) {
                            OutlinedButton(
                                onClick = onSecondaryAction,
                            ) {
                                Text(secondaryActionLabel)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(
                modifier = Modifier.height(16.dp)
            )
        }
    }
}

@Composable
private fun AccountContent(
    account: MobileAccountHome,
    onOpenCredits: () -> Unit,
    onOpenPassword: () -> Unit,
    onSignOut: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(
            24.dp
        ),
    ) {

        item {
            AccountProfileSection(
                profile = account.accountProfile,
                onOpenProfile = onOpenProfile,
            )
        }

        item {
            AccountBasicInfoSection(
                profile = account.accountProfile,
            )
        }

        item {
            AccountCreditsSection(
                balance = account.balance,
                onOpenCredits = onOpenCredits,
            )
        }

        item {
            AccountNotificationSection()
        }

        item {
            AccountSecuritySection(
                profile = account.accountProfile,
                onOpenPassword = onOpenPassword,
            )
        }

        item {
            AccountSignOutButton(
                onSignOut = onSignOut,
            )
        }

        item {
            Spacer(modifier =Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AccountSignOutButton(
    onSignOut: () -> Unit,
) {
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = onSignOut,
    ) {

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Logout,
            contentDescription = null,
        )

        Spacer(modifier =Modifier.padding(horizontal = 4.dp))

        Text(
            text = "退出登录",
            color = MaterialTheme.colorScheme.error,
        )
    }
}