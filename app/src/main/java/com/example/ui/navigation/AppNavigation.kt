package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

object AppNavRoutes {
    const val EMERGENCY = "emergency"
    const val LEARNING = "learning"
    const val SOS = "sos"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val CONTACT = PROFILE
    const val FIRST_AID_CATEGORIES = "first_aid_categories"
}

enum class MainSectionDestination(
    val route: String,
    val label: String,
    val contentDescription: String,
    val bottomTestTag: String,
    val railTestTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    EMERGENCY(
        route = AppNavRoutes.EMERGENCY,
        label = "کمک‌های اولیه",
        contentDescription = "کمک‌های اولیه",
        bottomTestTag = "tab_emergency",
        railTestTag = "rail_tab_emergency",
        selectedIcon = Icons.Filled.MedicalServices,
        unselectedIcon = Icons.Outlined.MedicalServices
    ),
    LEARNING(
        route = AppNavRoutes.LEARNING,
        label = "دوره‌های تخصصی",
        contentDescription = "دوره‌های تخصصی",
        bottomTestTag = "tab_learning",
        railTestTag = "rail_tab_learning",
        selectedIcon = Icons.Filled.School,
        unselectedIcon = Icons.Outlined.School
    ),
    SOS(
        route = AppNavRoutes.SOS,
        label = "SOS",
        contentDescription = "امداد فوری SOS",
        bottomTestTag = "tab_sos",
        railTestTag = "rail_tab_sos",
        selectedIcon = Icons.Filled.Warning,
        unselectedIcon = Icons.Outlined.Warning
    ),
    SETTINGS(
        route = AppNavRoutes.SETTINGS,
        label = "تنظیمات",
        contentDescription = "تنظیمات",
        bottomTestTag = "tab_settings",
        railTestTag = "rail_tab_settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    ),
    PROFILE(
        route = AppNavRoutes.PROFILE,
        label = "پروفایل",
        contentDescription = "پروفایل",
        bottomTestTag = "tab_profile",
        railTestTag = "rail_tab_profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )
}

fun NavDestination?.isDestinationSelected(route: String): Boolean {
    return this?.hierarchy?.any { it.route == route } == true
}

fun NavHostController.navigateToMainSection(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
