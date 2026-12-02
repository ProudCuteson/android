package top.role.android.core.notification.installation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import kotlinx.coroutines.delay

import top.role.android.core.notification.fcm.FcmTokenManager

@Composable
fun InstallationLifecycle(

    coordinator: InstallationCoordinator,

    remoteOnline: Boolean,

    binding: InstallationCoordinator.Binding,

    authenticatedUserId: String?,

    ) {

    val lifecycleOwner = LocalLifecycleOwner.current

    val fcmToken by
    FcmTokenManager.token.collectAsStateWithLifecycle()

    var foregroundVersion by remember {
        mutableIntStateOf(0)
    }

    // MARK: - Foreground Observation

    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                FcmTokenManager.refresh()

                foregroundVersion++
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // MARK: - Installation Synchronization

    LaunchedEffect(
        coordinator,
        remoteOnline,
        binding,
        authenticatedUserId,
        fcmToken,
        foregroundVersion,
    ) {

        if (!remoteOnline) {
            return@LaunchedEffect
        }

        repeat(3) { attempt ->

            val success = coordinator.synchronize(

                fcmToken = fcmToken,

                binding = binding,
            )

            if (success) {
                return@LaunchedEffect
            }

            if (attempt < 2) {
                delay(3000L * (attempt + 1))
            }
        }
    }
}