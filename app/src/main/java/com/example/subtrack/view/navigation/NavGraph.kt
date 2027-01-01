package com.example.subtrack.view.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.subtrack.R
import com.example.subtrack.model.dto.Role
import com.example.subtrack.view.auth.LoginScreen
import com.example.subtrack.view.auth.RegisterScreen
import com.example.subtrack.view.catalog.ServiceFormScreen
import com.example.subtrack.view.components.LoadingView
import com.example.subtrack.view.group.GroupDetailScreen
import com.example.subtrack.view.group.GroupFormScreen
import com.example.subtrack.view.member.MemberFormScreen
import com.example.subtrack.view.navigation.route.GroupDetailDestination
import com.example.subtrack.view.navigation.route.GroupFormDestination
import com.example.subtrack.view.navigation.route.LoginDestination
import com.example.subtrack.view.navigation.route.MainDestination
import com.example.subtrack.view.navigation.route.MemberFormDestination
import com.example.subtrack.view.navigation.route.PaymentFormDestination
import com.example.subtrack.view.navigation.route.RegisterDestination
import com.example.subtrack.view.navigation.route.ServiceFormDestination
import com.example.subtrack.view.navigation.route.SubscriptionDetailDestination
import com.example.subtrack.view.navigation.route.SubscriptionFormDestination
import com.example.subtrack.view.payment.PaymentFormScreen
import com.example.subtrack.view.subscription.SubscriptionDetailScreen
import com.example.subtrack.view.subscription.SubscriptionFormScreen
import com.example.subtrack.view.theme.Motion
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.auth.SessionStatus
import com.example.subtrack.viewmodel.auth.SessionViewModel

// Kerangka utama aplikasi: menunggu sesi terbaca, lalu menampilkan NavHost
@Composable
fun SubTrackNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val status by sessionViewModel.status.collectAsStateWithLifecycle()

    val activeEntry by navController.currentBackStackEntryAsState()
    val activeRoute = activeEntry?.destination?.route

    // Tab yang sedang tampil di halaman utama berheader gelap (Dashboard dan Profil)
    var hasDarkTab by rememberSaveable { mutableStateOf(true) }

    // Header login dan register, serta header Dashboard dan Profil berlatar gelap, jadi ikon status bar harus terang
    SystemBarIcons(
        darkTop = activeRoute == LoginDestination.route || activeRoute == RegisterDestination.route ||
            (activeRoute == MainDestination.route && hasDarkTab)
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Tunggu sesi selesai dibaca dari DataStore sebelum menentukan layar awal
        if (status is SessionStatus.Loading) {
            LoadingView()
        } else {
            AppNavHost(
                status = status,
                navController = navController,
                onDarkHeaderChange = { hasDarkTab = it }
            )
        }
    }
}

// Warna ikon status bar dan navigation bar mengikuti gelap terangnya latar
@Composable
private fun SystemBarIcons(darkTop: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val darkTheme = isSystemInDarkTheme()
    LaunchedEffect(window, darkTheme, darkTop) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme && !darkTop
            isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

// Grafik navigasi: semua rute aplikasi
@Composable
private fun AppNavHost(
    status: SessionStatus,
    navController: NavHostController,
    onDarkHeaderChange: (Boolean) -> Unit
) {

    // Layar awal ditentukan sekali saat aplikasi dibuka: ada sesi -> halaman utama, tidak ada -> login
    val startRoute = rememberSaveable {
        if (status is SessionStatus.LoggedIn) MainDestination.route else LoginDestination.route
    }

    // Sesi terhapus (logout atau refresh token gagal) -> kembali ke login, back stack dikosongkan
    LaunchedEffect(status) {
        if (status !is SessionStatus.LoggedOut) return@LaunchedEffect
        val currentRoute = navController.currentDestination?.route
        if (currentRoute != LoginDestination.route && currentRoute != RegisterDestination.route) {
            navController.navigate(LoginDestination.route) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    // Halaman baru naik 8dp sambil fade di atas halaman lama; saat kembali geraknya dibalik.
    // Halaman lama tetap utuh di bawahnya supaya latar jendela tidak sempat terlihat.
    val pageOffset = with(LocalDensity.current) { dimensionResource(R.dimen.motion_page_offset).roundToPx() }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        enterTransition = {
            fadeIn(Motion.spec(Motion.PAGE_MS)) + slideInVertically(Motion.spec(Motion.PAGE_MS)) { pageOffset }
        },
        exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = {
            fadeOut(Motion.spec(Motion.PAGE_MS)) + slideOutVertically(Motion.spec(Motion.PAGE_MS)) { pageOffset }
        }
    ) {
        composable(LoginDestination.route) {
            LoginScreen(
                onLoginSuccess = { navController.toMainScreen() },
                onGoToRegister = { navController.navigate(RegisterDestination.route) }
            )
        }
        composable(RegisterDestination.route) {
            RegisterScreen(
                onRegisterSuccess = { navController.toMainScreen() },
                // Register selalu dibuka dari login, jadi cukup kembali ke layar sebelumnya
                onGoToLogin = { navController.popBackStack() }
            )
        }
        composable(MainDestination.route) { entry ->
            val session = status as? SessionStatus.LoggedIn
            val role = session?.role ?: Role.USER
            // Pesan hasil dari form (disimpan form di savedStateHandle entry ini sebelum ditutup)
            val resultMessage by entry.savedStateHandle
                .getStateFlow<Int?>(KEY_RESULT_MESSAGE, null)
                .collectAsStateWithLifecycle()
            // Penanda muat ulang daftar langganan (diset saat langganan diubah dari layar detail)
            val needsReload by entry.savedStateHandle
                .getStateFlow(KEY_RELOAD, false)
                .collectAsStateWithLifecycle()
            MainScreen(
                role = role,
                name = session?.name.orEmpty(),
                onAddService = { navController.navigate(ServiceFormDestination.buildRoute()) },
                onEditService = { id -> navController.navigate(ServiceFormDestination.buildRoute(id)) },
                onAddSubscription = { navController.navigate(SubscriptionFormDestination.buildRoute()) },
                onSubscriptionDetail = { id -> navController.navigate(SubscriptionDetailDestination.buildRoute(id)) },
                onAddGroup = { navController.navigate(GroupFormDestination.buildRoute()) },
                onGroupDetail = { id -> navController.navigate(GroupDetailDestination.buildRoute(id)) },
                resultMessage = resultMessage,
                onResultMessageHandled = { entry.savedStateHandle[KEY_RESULT_MESSAGE] = null },
                needsReload = needsReload,
                onReloadHandled = { entry.savedStateHandle[KEY_RELOAD] = false },
                onDarkHeaderChange = onDarkHeaderChange,
                onMarkReload = { entry.savedStateHandle[KEY_RELOAD] = true }
            )
        }
        composable(
            route = ServiceFormDestination.route,
            // id opsional: default -1 berarti mode tambah
            arguments = listOf(navArgument(ServiceFormDestination.ARG_ID) {
                type = NavType.IntType
                defaultValue = -1
            })
        ) {
            ServiceFormScreen(
                onBack = { navController.navigateUp() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) }
            )
        }
        composable(
            route = SubscriptionDetailDestination.route,
            arguments = listOf(navArgument(SubscriptionDetailDestination.ARG_ID) { type = NavType.IntType })
        ) { entry ->
            // Pesan hasil dari form ubah yang dibuka dari detail ini
            val resultMessage by entry.savedStateHandle
                .getStateFlow<Int?>(KEY_RESULT_MESSAGE, null)
                .collectAsStateWithLifecycle()
            SubscriptionDetailScreen(
                onBack = { navController.navigateUp() },
                onEdit = { id -> navController.navigate(SubscriptionFormDestination.buildRoute(id)) },
                onAddPayment = { subscriptionId ->
                    navController.navigate(PaymentFormDestination.buildRoute(subscriptionId))
                },
                onEditPayment = { subscriptionId, paymentId ->
                    navController.navigate(PaymentFormDestination.buildRoute(subscriptionId, paymentId))
                },
                onDone = { messageRes -> navController.backWithMessage(messageRes) },
                resultMessage = resultMessage,
                onResultMessageHandled = { entry.savedStateHandle[KEY_RESULT_MESSAGE] = null }
            )
        }
        composable(
            route = SubscriptionFormDestination.route,
            // id opsional: default -1 berarti mode tambah
            arguments = listOf(navArgument(SubscriptionFormDestination.ARG_ID) {
                type = NavType.IntType
                defaultValue = -1
            })
        ) {
            SubscriptionFormScreen(
                onBack = { navController.navigateUp() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) }
            )
        }
        composable(
            route = PaymentFormDestination.route,
            // paymentId opsional: default -1 berarti mode tambah
            arguments = listOf(
                navArgument(PaymentFormDestination.ARG_SUBSCRIPTION_ID) { type = NavType.IntType },
                navArgument(PaymentFormDestination.ARG_PAYMENT_ID) {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) {
            // Dibuka dari detail langganan; pesan hasil membuat detail memuat ulang riwayat pembayaran
            PaymentFormScreen(
                onBack = { navController.navigateUp() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) }
            )
        }
        composable(
            route = GroupDetailDestination.route,
            arguments = listOf(navArgument(GroupDetailDestination.ARG_ID) { type = NavType.IntType })
        ) { entry ->
            // Pesan hasil dari form ubah yang dibuka dari detail ini
            val resultMessage by entry.savedStateHandle
                .getStateFlow<Int?>(KEY_RESULT_MESSAGE, null)
                .collectAsStateWithLifecycle()
            GroupDetailScreen(
                onBack = { navController.navigateUp() },
                onEdit = { id -> navController.navigate(GroupFormDestination.buildRoute(id)) },
                onAddMember = { groupId -> navController.navigate(MemberFormDestination.buildRoute(groupId)) },
                onEditMember = { groupId, memberId ->
                    navController.navigate(MemberFormDestination.buildRoute(groupId, memberId))
                },
                // Status iuran diubah atau anggota dihapus langsung di detail -> daftar grup ikut dimuat ulang
                onMemberChanged = { navController.markMainReload() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) },
                resultMessage = resultMessage,
                onResultMessageHandled = { entry.savedStateHandle[KEY_RESULT_MESSAGE] = null }
            )
        }
        composable(
            route = MemberFormDestination.route,
            // memberId opsional: default -1 berarti mode tambah
            arguments = listOf(
                navArgument(MemberFormDestination.ARG_GROUP_ID) { type = NavType.IntType },
                navArgument(MemberFormDestination.ARG_MEMBER_ID) {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) {
            // Dibuka dari detail grup; pesan hasil membuat detail memuat ulang anggota dan ringkasan iuran
            MemberFormScreen(
                onBack = { navController.navigateUp() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) }
            )
        }
        composable(
            route = GroupFormDestination.route,
            // id opsional: default -1 berarti mode tambah
            arguments = listOf(navArgument(GroupFormDestination.ARG_ID) {
                type = NavType.IntType
                defaultValue = -1
            })
        ) {
            GroupFormScreen(
                onBack = { navController.navigateUp() },
                onDone = { messageRes -> navController.backWithMessage(messageRes) }
            )
        }
    }
}

// Pindah ke halaman utama dan hapus login (serta register) dari back stack,
// supaya tombol kembali tidak membuka layar login lagi
private fun NavHostController.toMainScreen() {
    navigate(MainDestination.route) {
        popUpTo(LoginDestination.route) { inclusive = true }
    }
}

// Tutup layar dan titipkan pesan hasil ke layar sebelumnya (halaman utama atau detail).
// Jika layar sebelumnya bukan halaman utama (contoh form ubah dibuka dari detail),
// halaman utama juga diberi penanda agar daftarnya dimuat ulang saat dibuka kembali.
private fun NavHostController.backWithMessage(messageRes: Int) {
    val previous = previousBackStackEntry
    previous?.savedStateHandle?.set(KEY_RESULT_MESSAGE, messageRes)
    if (previous?.destination?.route != MainDestination.route) markMainReload()
    popBackStack()
}

// Beri penanda agar daftar di halaman utama dimuat ulang saat dibuka kembali
private fun NavHostController.markMainReload() {
    val mainEntry = try {
        getBackStackEntry(MainDestination.route)
    } catch (e: IllegalArgumentException) {
        null
    }
    mainEntry?.savedStateHandle?.set(KEY_RELOAD, true)
}

// Kunci savedStateHandle untuk pesan hasil form dan penanda muat ulang daftar
private const val KEY_RESULT_MESSAGE = "pesan_hasil"
private const val KEY_RELOAD = "muat_ulang"
