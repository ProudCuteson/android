package top.role.android.core.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import top.role.android.core.auth.AppSession

private val Context.sessionDataStore by preferencesDataStore(
    name = "toprole_session"
)

class SessionStorage(
    private val context: Context,
) {

    private companion object {

        val ACCESS_TOKEN =
            stringPreferencesKey("access_token")

        val EXPIRES_AT =
            longPreferencesKey("expires_at")

        val PHONE =
            stringPreferencesKey("phone")

        val REMOTE_USER_ID =
            stringPreferencesKey("remote_user_id")
    }

    private val dataStore =
        context.applicationContext.sessionDataStore

    // MARK: - Remote Session

    val session: Flow<AppSession?> =
        dataStore.data.map { preferences ->

            val accessToken = preferences[ACCESS_TOKEN]
            val expiresAt = preferences[EXPIRES_AT]
            val userId = preferences[REMOTE_USER_ID]
            val phone = preferences[PHONE]

            if (
                accessToken.isNullOrBlank() ||
                expiresAt == null ||
                userId.isNullOrBlank() ||
                phone.isNullOrBlank()
            ) {
                null
            } else {
                AppSession(
                    accessToken = accessToken,
                    expiresAt = expiresAt,
                    userId = userId,
                    phone = phone,
                )
            }
        }

    // MARK: - Stored Remote Identity

    /**
     * 当前持久化的远端账户身份。
     *
     * 不代表认证已经成功。
     * 用于确定当前应该进入哪个 LocalRoom。
     */
    val storedRemoteUserId: Flow<String?> =
        dataStore.data.map { preferences ->

            preferences[REMOTE_USER_ID]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }

    // MARK: - Save Session

    /**
     * 保存远端登录 Session。
     *
     * 不操作 LocalRoom。
     */
    suspend fun saveSession(
        session: AppSession,
    ) {
        require(session.userId.isNotBlank()) {
            "Remote userId must not be blank."
        }

        dataStore.edit { preferences ->

            preferences[ACCESS_TOKEN] =
                session.accessToken

            preferences[EXPIRES_AT] =
                session.expiresAt

            preferences[REMOTE_USER_ID] =
                session.userId

            preferences[PHONE] =
                session.phone
        }
    }

    // MARK: - Clear Remote Session

    /**
     * 显式退出远端账户。
     *
     * 清除远端身份后，应用将切换到 Guest Room。
     *
     * 不删除任何 LocalRoom 或 LocalNote。
     */
    suspend fun clearRemoteSession() {
        dataStore.edit { preferences ->

            preferences.remove(ACCESS_TOKEN)
            preferences.remove(EXPIRES_AT)
            preferences.remove(REMOTE_USER_ID)
            preferences.remove(PHONE)
        }
    }

    // MARK: - Clear All

    /**
     * 完整清除认证信息。
     *
     * 不操作 NoteDatabase。
     */
    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
