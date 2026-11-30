package top.role.android.feature.main.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

import top.role.android.app.navigation.NoteAdoptionRoute
import top.role.android.feature.note.adoption.NoteAdoptionScreen

fun NavGraphBuilder.noteAdoptionNavGraph(
    navController: NavHostController,
    dependencies: MainNavigationDependencies,
) {
    composable(
        route = NoteAdoptionRoute.route,
    ) {
        val guestRoomId = dependencies.guestRoomId

        if (guestRoomId.isNullOrBlank()) {
            // 理论上已登录且存在认领入口时，不应该发生
            // 这里可以返回上一页
            LaunchedEffect(Unit) {
                navController.popBackStack()
            }
        } else {
            NoteAdoptionScreen(
                guestRoomId = guestRoomId,
                targetRoomId = dependencies.activeLocalRoomId,
                repository = dependencies.localNoteRepository,
                onBack = {
                    navController.popBackStack()
                },
            )
        }
    }
}