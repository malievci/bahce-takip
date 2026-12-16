package com.bahce.takip.ui

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bahce.takip.data.Category

@Composable
fun AppNav(
    openTreeId: Long? = null,
    onOpenHandled: () -> Unit = {}
) {
    val nav = rememberNavController()
    val vm: TreeViewModel = viewModel()
    val treeArg = listOf(navArgument("treeId") { type = NavType.LongType })
    val context = LocalContext.current

    // Kaydetme, silme gibi işlemler başarısız olursa kullanıcıya kısa bir uyarı gösterilir.
    LaunchedEffect(vm) {
        vm.errors.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    // Bildirime dokunulunca ilgili ağacın bakım sekmesi açılır.
    LaunchedEffect(openTreeId) {
        if (openTreeId != null) {
            nav.navigate("tree/$openTreeId?tab=1")
            onOpenHandled()
        }
    }

    NavHost(
        navController = nav,
        startDestination = "home",
        enterTransition = { fadeIn(tween(150)) },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(150)) },
        popExitTransition = { fadeOut(tween(150)) }
    ) {
        composable("home") {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate("add") },
                onOpen = { id -> nav.navigate("tree/$id") },
                onEdit = { id -> nav.navigate("edit/$id") },
                onSettings = { nav.navigate("settings") },
                onGarden = { nav.navigate("garden") },
                onTracker = { nav.navigate("tracker") },
                onCategory = { code -> nav.navigate("category/$code") }
            )
        }
        composable(
            route = "category/{code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { entry ->
            val code = entry.arguments?.getString("code") ?: Category.AGAC
            CategoryScreen(
                vm = vm,
                category = code,
                onBack = { nav.popBackStack() },
                onOpen = { id -> nav.navigate("tree/$id") },
                onEdit = { id -> nav.navigate("edit/$id") },
                onAdd = { nav.navigate("add?category=$code") }
            )
        }
        composable("settings") {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onOpenSpecies = { nav.navigate("species") }
            )
        }
        composable("species") {
            SpeciesListScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpen = { id -> nav.navigate("species/$id") }
            )
        }
        composable(
            route = "species/{speciesId}",
            arguments = listOf(navArgument("speciesId") { type = NavType.LongType })
        ) { entry ->
            SpeciesEditScreen(
                vm = vm,
                speciesId = entry.arguments?.getLong("speciesId") ?: 0L,
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            route = "notes/{treeId}",
            arguments = treeArg
        ) { entry ->
            NotesScreen(
                vm = vm,
                treeId = entry.arguments?.getLong("treeId") ?: 0L,
                onBack = { nav.popBackStack() }
            )
        }
        composable("tracker") {
            TrackerScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenTree = { id -> nav.navigate("tree/$id?tab=1") }
            )
        }
        composable("garden") {
            GardenScreen(
                vm = vm,
                onBack = { nav.popBackStack() },
                onOpenTree = { id -> nav.navigate("tree/$id") }
            )
        }
        composable(
            route = "add?category={category}",
            arguments = listOf(navArgument("category") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { entry ->
            TreeFormScreen(
                vm = vm,
                treeId = null,
                onBack = { nav.popBackStack() },
                initialCategory = entry.arguments?.getString("category")
            )
        }
        composable("edit/{treeId}", arguments = treeArg) { entry ->
            TreeFormScreen(
                vm = vm,
                treeId = entry.arguments?.getLong("treeId"),
                onBack = { nav.popBackStack() }
            )
        }
        composable(
            route = "tree/{treeId}?tab={tab}",
            arguments = treeArg + navArgument("tab") {
                type = NavType.IntType
                defaultValue = 0
            }
        ) { entry ->
            val id = entry.arguments?.getLong("treeId") ?: 0L
            DetailScreen(
                vm = vm,
                treeId = id,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("edit/$id") },
                onNotes = { nav.navigate("notes/$id") },
                onAddMaintenance = { nav.navigate("maintenance/$id/0") },
                onOpenMaintenance = { recordId -> nav.navigate("maintenance/$id/$recordId") },
                initialTab = entry.arguments?.getInt("tab") ?: 0
            )
        }
        composable(
            route = "maintenance/{treeId}/{recordId}",
            arguments = listOf(
                navArgument("treeId") { type = NavType.LongType },
                navArgument("recordId") { type = NavType.LongType }
            )
        ) { entry ->
            MaintenanceFormScreen(
                vm = vm,
                treeId = entry.arguments?.getLong("treeId") ?: 0L,
                recordId = entry.arguments?.getLong("recordId") ?: 0L,
                onBack = { nav.popBackStack() }
            )
        }
    }
}
