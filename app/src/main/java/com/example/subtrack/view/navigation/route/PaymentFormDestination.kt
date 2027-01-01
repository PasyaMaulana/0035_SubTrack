package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.payment.PaymentFormViewModel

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
