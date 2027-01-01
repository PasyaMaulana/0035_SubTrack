package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.catalog.ServiceFormViewModel

// Form tambah/ubah layanan katalog (admin). id opsional: tanpa id = tambah, dengan id = ubah
object ServiceFormDestination : NavigationDestination {
    private const val BASE = "form_layanan"
    const val ARG_ID = ServiceFormViewModel.ARG_ID
    override val route = "$BASE?$ARG_ID={$ARG_ID}"
    override val titleRes = R.string.title_add_service

    // Rute tujuan navigasi, contoh "form_layanan" atau "form_layanan?id=5"
    fun buildRoute(id: Int? = null): String = if (id == null) BASE else "$BASE?$ARG_ID=$id"
}
