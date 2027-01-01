package com.example.subtrack.view.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.subtrack.R
import com.example.subtrack.model.dto.Role
import com.example.subtrack.view.catalog.CatalogScreen
import com.example.subtrack.view.dashboard.DashboardScreen
import com.example.subtrack.view.group.GroupScreen
import com.example.subtrack.view.navigation.route.MainMenu
import com.example.subtrack.view.profile.ProfileScreen
import com.example.subtrack.view.subscription.SubscriptionScreen
import com.example.subtrack.view.theme.Motion

// Halaman utama setelah login: Scaffold + NavigationBar bawah, menu sesuai role.
// Layar form (tambah/ubah) dibuka di NavGraph utama lewat callback onXxx supaya tampil tanpa NavigationBar.
// resultMessage = pesan dari form yang baru ditutup, diteruskan ke tab yang sedang tampil.
// needsReload = data berubah dari layar lain (detail langganan/grup), daftar tab yang tampil dimuat ulang tanpa pesan.
// onDarkHeaderChange = memberi tahu NavGraph apakah tab aktif berheader gelap, untuk warna ikon status bar.
// onMarkReload = minta tab lain memuat ulang daftarnya (dipakai dashboard setelah menerima pesan hasil).
@Composable
fun MainScreen(
    role: Role,
    name: String,
    onAddService: () -> Unit,
    onEditService: (Int) -> Unit,
    onAddSubscription: () -> Unit,
    onSubscriptionDetail: (Int) -> Unit,
    onAddGroup: () -> Unit,
    onGroupDetail: (Int) -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    needsReload: Boolean,
    onReloadHandled: () -> Unit,
    onMarkReload: () -> Unit,
    onDarkHeaderChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // NavController terpisah khusus perpindahan antar-tab
    val navControllerTab = rememberNavController()
    val activeEntry by navControllerTab.currentBackStackEntryAsState()
    val menu = MainMenu.forRole(role)

    // Dashboard dan Profil memakai BrandHeader biru gelap; Dashboard juga tab pertama saat route belum terbaca
    val activeRoute = activeEntry?.destination?.route ?: MainMenu.DASHBOARD.route
    val hasDarkHeader = activeRoute == MainMenu.DASHBOARD.route || activeRoute == MainMenu.PROFILE.route
    LaunchedEffect(hasDarkHeader) { onDarkHeaderChange(hasDarkHeader) }

    // Pindah tab dengan pola standar bottom navigation: back stack tab tidak menumpuk,
    // state tiap tab disimpan dan dipulihkan
    fun switchTab(destination: MainMenu) {
        navControllerTab.navigate(destination.route) {
            popUpTo(navControllerTab.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            // Bar navigasi putih polos dengan garis tipis di atas, tanpa bayangan
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 0.dp
                ) {
                    menu.forEach { item ->
                        val selected = activeEntry?.destination?.hierarchy?.any { it.route == item.route } == true
                        NavItem(
                            item = item,
                            selected = selected,
                            onClick = { switchTab(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        // Hanya padding bawah (tinggi NavigationBar). Padding atas tidak dipakai karena
        // setiap tab punya Scaffold + TopAppBar sendiri yang sudah mengurus status bar.
        val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
        NavHost(
            navController = navControllerTab,
            startDestination = MainMenu.DASHBOARD.route,
            // Antar tab cukup fade, tanpa gerakan
            enterTransition = { fadeIn(Motion.spec(Motion.PAGE_MS)) },
            exitTransition = { fadeOut(Motion.spec(Motion.PAGE_MS)) },
            modifier = Modifier
                .padding(bottomPadding)
                .consumeWindowInsets(bottomPadding)
        ) {
            menu.forEach { item ->
                composable(item.route) {
                    when (item) {
                        MainMenu.DASHBOARD -> DashboardScreen(
                            role = role,
                            name = name,
                            onSubscriptionDetail = onSubscriptionDetail,
                            onGoToGroups = { switchTab(MainMenu.GROUP) },
                            resultMessage = resultMessage,
                            // Dashboard tidak memegang daftar; tab Langganan/Patungan diminta memuat ulang
                            onResultMessageHandled = {
                                onResultMessageHandled()
                                onMarkReload()
                            }
                        )
                        MainMenu.CATALOG -> CatalogScreen(
                            onAdd = onAddService,
                            onEdit = onEditService,
                            resultMessage = resultMessage,
                            onResultMessageHandled = onResultMessageHandled
                        )
                        MainMenu.SUBSCRIPTION -> SubscriptionScreen(
                            onAdd = onAddSubscription,
                            onDetail = onSubscriptionDetail,
                            resultMessage = resultMessage,
                            onResultMessageHandled = onResultMessageHandled,
                            needsReload = needsReload,
                            onReloadHandled = onReloadHandled
                        )
                        MainMenu.GROUP -> GroupScreen(
                            onAdd = onAddGroup,
                            onDetail = onGroupDetail,
                            resultMessage = resultMessage,
                            onResultMessageHandled = onResultMessageHandled,
                            needsReload = needsReload,
                            onReloadHandled = onReloadHandled
                        )
                        MainMenu.PROFILE -> ProfileScreen()
                    }
                }
            }
        }
    }
}

// Satu tab navigasi bawah: tab aktif cukup ditandai warna biru pada ikon dan teks,
// tanpa kotak di belakang ikon dan tanpa efek riak saat ditekan
@Composable
private fun NavItem(item: MainMenu, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = Motion.spec(Motion.PAGE_MS),
        label = "navItem"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small), Alignment.CenterVertically),
        modifier = modifier
            .height(dimensionResource(R.dimen.nav_bar_height))
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = SemanticsRole.Tab,
                onClick = onClick
            )
    ) {
        Icon(imageVector = item.icon, contentDescription = null, tint = color)
        Text(
            text = stringResource(item.titleRes),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1
        )
    }
}
