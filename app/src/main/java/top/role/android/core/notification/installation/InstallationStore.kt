package top.role.android.core.notification.installation

import android.content.Context
import android.util.AtomicFile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

import java.io.File
import java.io.FileNotFoundException
import java.security.SecureRandom
import java.util.UUID

class InstallationStore(
    context: Context,
) {

    private val appContext =
        context.applicationContext

    private val identityFile =
        AtomicFile(
            File(
                appContext.noBackupFilesDir,
                "notification_installation.json",
            )
        )

    // MARK: - Load or Create

    suspend fun getOrCreate(): InstallationIdentity =
        withContext(Dispatchers.IO) {

            synchronized(lock) {

                readExisting()
                    ?: createIdentity().also {
                        save(it)
                    }
            }
        }

    // MARK: - Read

    private fun readExisting(): InstallationIdentity? {

        val bytes = try {

            identityFile.readFully()

        } catch (_: FileNotFoundException) {

            return null
        }

        return Json.decodeFromString<InstallationIdentity>(
            bytes.decodeToString()
        )
    }

    // MARK: - Create

    private fun createIdentity(): InstallationIdentity {

        return InstallationIdentity(

            installationId =
                UUID.randomUUID().toString(),

            installationSecret =
                generateSecret(),
        )
    }

    // MARK: - Secret

    private fun generateSecret(): String {

        val bytes = ByteArray(32)

        SecureRandom().nextBytes(bytes)

        return bytes.joinToString("") { byte ->

            (byte.toInt() and 0xff)
                .toString(16)
                .padStart(2, '0')
        }
    }

    // MARK: - Save

    private fun save(
        identity: InstallationIdentity,
    ) {

        val bytes =
            Json.encodeToString(identity)
                .encodeToByteArray()

        val stream =
            identityFile.startWrite()

        try {

            stream.write(bytes)

            identityFile.finishWrite(stream)

        } catch (error: Exception) {

            identityFile.failWrite(stream)

            throw error
        }
    }

    companion object {

        private val lock = Any()
    }
}