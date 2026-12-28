package com.example.subtrack.view.navigation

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
import com.example.subtrack.viewmodel.catalog.ServiceFormViewModel
import com.example.subtrack.viewmodel.group.GroupDetailViewModel
import com.example.subtrack.viewmodel.group.GroupFormViewModel
import com.example.subtrack.viewmodel.member.MemberFormViewModel
import com.example.subtrack.viewmodel.payment.PaymentFormViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionDetailViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionFormViewModel

// Kontrak setiap destinasi: route (alamat navigasi) dan judul layar
interface NavigationDestination {
    val route: String
    @get:StringRes val titleRes: Int
}

object LoginDestination : NavigationDestination {
    override val route = "login"
    override val titleRes = R.string.login_title
}

object RegisterDestination : NavigationDestination {
    override val route = "register"
    override val titleRes = R.string.register_title
}

// Halaman utama: wadah NavigationBar bawah beserta tab-tabnya
object MainDestination : NavigationDestination {
    override val route = "utama"
    override val titleRes = R.string.app_name
}

// Form tambah/ubah layanan katalog (admin). id opsional: tanpa id = tambah, dengan id = ubah
object ServiceFormDestination : NavigationDestination {
    private const val BASE = "form_layanan"
    const val ARG_ID = ServiceFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_service

    // Rute tujuan navigasi, contoh "form_layanan" atau "form_layanan?id=5"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}

// Detail langganan (user). id wajib, contoh "detail_langganan/5"
object SubscriptionDetailDestination : NavigationDestination {
    private const val BASE = "detail_langganan"
    const val ARG_ID = SubscriptionDetailViewModel.ARG_ID
    override val route = "$BASE/{$ARG_ID}"
    override val titleRes = R.string.title_subscription_detail

    fun buildRoute(id: Int): String = "$BASE/$id"
}

// Form tambah/ubah langganan (user). id opsional: tanpa id = tambah, dengan id = ubah
object SubscriptionFormDestination : NavigationDestination {
    private const val BASE = "form_langganan"
    const val ARG_ID = SubscriptionFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_subscription

    // Rute tujuan navigasi, contoh "form_langganan" atau "form_langganan?id=5"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}

// Form tambah/ubah pembayaran satu langganan. subscriptionId wajib, paymentId opsional (ada = ubah)
object PaymentFormDestination : NavigationDestination {
    private const val BASE = "form_pembayaran"
    const val ARG_SUBSCRIPTION_ID = PaymentFormViewModel.ARG_SUBSCRIPTION_ID
    const val ARG_PAYMENT_ID = PaymentFormViewModel.ARG_PAYMENT_ID
    override val route = "$BASE/{$ARG_SUBSCRIPTION_ID}?$ARG_PAYMENT_ID={$ARG_PAYMENT_ID}"
    override val titleRes = R.string.title_add_payment

    // Contoh "form_pembayaran/5" (tambah) atau "form_pembayaran/5?idPembayaran=9" (ubah)
    fun buildRoute(subscriptionId: Int, paymentId: Int? = null): String =
        if (paymentId == null) "$BASE/$subscriptionId" else "$BASE/$subscriptionId?$ARG_PAYMENT_ID=$paymentId"
}

// Detail grup patungan (user). id wajib, contoh "detail_grup/3"
object GroupDetailDestination : NavigationDestination {
    private const val BASE = "detail_grup"
    const val ARG_ID = GroupDetailViewModel.ARG_ID
    override val route = "$BASE/{$ARG_ID}"
    override val titleRes = R.string.title_group_detail

    fun buildRoute(id: Int): String = "$BASE/$id"
}

// Form tambah/ubah grup patungan (user). id opsional: tanpa id = tambah, dengan id = ubah
object GroupFormDestination : NavigationDestination {
    private const val BASE = "form_grup"
    const val ARG_ID = GroupFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_group

    // Rute tujuan navigasi, contoh "form_grup" atau "form_grup?id=3"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}

// Form tambah/ubah anggota satu grup. groupId wajib, memberId opsional (ada = ubah)
object MemberFormDestination : NavigationDestination {
    private const val BASE = "form_anggota"
    const val ARG_GROUP_ID = MemberFormViewModel.ARG_GROUP_ID
    const val ARG_MEMBER_ID = MemberFormViewModel.ARG_MEMBER_ID
    override val route = "$BASE/{$ARG_GROUP_ID}?$ARG_MEMBER_ID={$ARG_MEMBER_ID}"
    override val titleRes = R.string.title_add_member

    // Contoh "form_anggota/3" (tambah) atau "form_anggota/3?idAnggota=7" (ubah)
    fun buildRoute(groupId: Int, memberId: Int? = null): String =
        if (memberId == null) "$BASE/$groupId" else "$BASE/$groupId?$ARG_MEMBER_ID=$memberId"
}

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
