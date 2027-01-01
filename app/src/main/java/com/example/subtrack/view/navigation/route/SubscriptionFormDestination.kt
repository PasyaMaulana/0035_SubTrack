package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.subscription.SubscriptionFormViewModel

// Form tambah/ubah langganan (user). id opsional: tanpa id = tambah, dengan id = ubah
object SubscriptionFormDestination : NavigationDestination {
    private const val BASE = "form_langganan"
    const val ARG_ID = SubscriptionFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_subscription

    // Rute tujuan navigasi, contoh "form_langganan" atau "form_langganan?id=5"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}
