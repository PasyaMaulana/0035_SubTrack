package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.subscription.SubscriptionDetailViewModel

// Detail langganan (user). id wajib, contoh "detail_langganan/5"
object SubscriptionDetailDestination : NavigationDestination {
    private const val BASE = "detail_langganan"
    const val ARG_ID = SubscriptionDetailViewModel.ARG_ID
    override val route = "$BASE/{$ARG_ID}"
    override val titleRes = R.string.title_subscription_detail

    fun buildRoute(id: Int): String = "$BASE/$id"
}
