package com.example.subtrack.view.navigation.route

import androidx.annotation.StringRes

// Kontrak setiap destinasi: route (alamat navigasi) dan judul layar
interface NavigationDestination {
    val route: String
    @get:StringRes val titleRes: Int
}
