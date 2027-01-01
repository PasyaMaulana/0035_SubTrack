package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.group.GroupFormViewModel

// Form tambah/ubah grup patungan (user). id opsional: tanpa id = tambah, dengan id = ubah
object GroupFormDestination : NavigationDestination {
    private const val BASE = "form_grup"
    const val ARG_ID = GroupFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_group

    // Rute tujuan navigasi, contoh "form_grup" atau "form_grup?id=3"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}
