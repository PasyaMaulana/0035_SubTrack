package com.example.subtrack.view.navigation

import com.example.subtrack.view.navigation.route.GroupDetailDestination
import com.example.subtrack.view.navigation.route.GroupFormDestination
import com.example.subtrack.view.navigation.route.LoginDestination
import com.example.subtrack.view.navigation.route.MainDestination
import com.example.subtrack.view.navigation.route.MainMenu
import com.example.subtrack.view.navigation.route.MemberFormDestination
import com.example.subtrack.view.navigation.route.PaymentFormDestination
import com.example.subtrack.view.navigation.route.RegisterDestination
import com.example.subtrack.view.navigation.route.ServiceFormDestination
import com.example.subtrack.view.navigation.route.SubscriptionDetailDestination
import com.example.subtrack.view.navigation.route.SubscriptionFormDestination
import org.junit.Assert.assertEquals
import org.junit.Test

// String route harus sama persis dengan SRS
class DestinationsTest {

    @Test
    fun routes_matchSrs() {
        assertEquals("login", LoginDestination.route)
        assertEquals("register", RegisterDestination.route)
        assertEquals("utama", MainDestination.route)
        assertEquals("form_layanan?id={id}", ServiceFormDestination.route)
        assertEquals("detail_langganan/{id}", SubscriptionDetailDestination.route)
        assertEquals("form_langganan?id={id}", SubscriptionFormDestination.route)
        assertEquals("form_pembayaran/{idLangganan}?idPembayaran={idPembayaran}", PaymentFormDestination.route)
        assertEquals("detail_grup/{id}", GroupDetailDestination.route)
        assertEquals("form_grup?id={id}", GroupFormDestination.route)
        assertEquals("form_anggota/{idGrup}?idAnggota={idAnggota}", MemberFormDestination.route)
    }

    @Test
    fun tabRoutes_matchSrs() {
        assertEquals(
            listOf("tab_dashboard", "tab_katalog", "tab_langganan", "tab_grup", "tab_profil"),
            MainMenu.entries.map { it.route }
        )
    }

    @Test
    fun buildRoute_usesSrsArguments() {
        assertEquals("form_pembayaran/5", PaymentFormDestination.buildRoute(5))
        assertEquals("form_pembayaran/5?idPembayaran=9", PaymentFormDestination.buildRoute(5, 9))
        assertEquals("form_anggota/3?idAnggota=7", MemberFormDestination.buildRoute(3, 7))
    }
}
