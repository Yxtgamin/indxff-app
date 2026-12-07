package com.indxff.core.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/** Shared navigation skeleton. Later phases register real screens in [graph]. */
@Composable
fun AppNavHost(startRoute: String, graph: NavGraphBuilder.() -> Unit) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = startRoute, builder = graph)
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
    }
}

fun NavGraphBuilder.placeholder(route: String, title: String = route) {
    composable(route) { PlaceholderScreen(title) }
}
