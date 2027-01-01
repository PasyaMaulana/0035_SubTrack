package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.group.GroupDetailViewModel

// Detail grup patungan (user). id wajib, contoh "detail_grup/3"
object GroupDetailDestination : NavigationDestination {
    private const val BASE = "detail_grup"
    const val ARG_ID = GroupDetailViewModel.ARG_ID
    override val route = "$BASE/{$ARG_ID}"
    override val titleRes = R.string.title_group_detail

    fun buildRoute(id: Int): String = "$BASE/$id"
}
