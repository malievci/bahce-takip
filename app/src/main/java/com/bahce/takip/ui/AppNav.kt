package com.bahce.takip.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val vm: TreeViewModel = viewModel()

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate("add") },
                onOpen = { id -> nav.navigate("tree/$id") }
            )
        }
        composable("add") {
            AddTreeScreen(vm = vm, onBack = { nav.popBackStack() })
        }
        composable(
            route = "tree/{treeId}",
            arguments = listOf(navArgument("treeId") { type = NavType.LongType })
        ) { entry ->
            DetailScreen(
                vm = vm,
                treeId = entry.arguments?.getLong("treeId") ?: 0L,
                onBack = { nav.popBackStack() }
            )
        }
    }
}
