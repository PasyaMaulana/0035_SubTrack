package com.example.subtrack.view.navigation.route

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.subtrack.R
import com.example.subtrack.model.dto.Role

// Tab di NavigationBar halaman utama
enum class MainMenu(
    override val route: String,
    @param:StringRes override val titleRes: Int,
    val icon: ImageVector
) : NavigationDestination {
    DASHBOARD("tab_dashboard", R.string.menu_dashboard, Icons.Filled.Dashboard),
    CATALOG("tab_katalog", R.string.menu_catalog, Icons.Filled.Storefront),
    SUBSCRIPTION("tab_langganan", R.string.menu_subscriptions, Icons.Filled.Subscriptions),
    GROUP("tab_grup", R.string.menu_groups, Icons.Filled.Groups),
    PROFILE("tab_profil", R.string.menu_profile, Icons.Filled.Person);

    companion object {
        // Menu berbeda per role: admin mengelola katalog, user mencatat langganan dan patungan
        fun forRole(role: Role): List<MainMenu> = when (role) {
            Role.ADMIN -> listOf(DASHBOARD, CATALOG, PROFILE)
            Role.USER -> listOf(DASHBOARD, SUBSCRIPTION, GROUP, PROFILE)
        }
    }
}
