package com.example.subtrack.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.subtrack.SubTrackApplication
import com.example.subtrack.viewmodel.auth.LoginViewModel
import com.example.subtrack.viewmodel.auth.RegisterViewModel
import com.example.subtrack.viewmodel.auth.SessionViewModel
import com.example.subtrack.viewmodel.catalog.CatalogViewModel
import com.example.subtrack.viewmodel.catalog.ServiceFormViewModel
import com.example.subtrack.viewmodel.dashboard.DashboardViewModel
import com.example.subtrack.viewmodel.group.GroupDetailViewModel
import com.example.subtrack.viewmodel.group.GroupFormViewModel
import com.example.subtrack.viewmodel.group.GroupViewModel
import com.example.subtrack.viewmodel.member.MemberFormViewModel
import com.example.subtrack.viewmodel.member.MemberListViewModel
import com.example.subtrack.viewmodel.payment.PaymentFormViewModel
import com.example.subtrack.viewmodel.payment.PaymentHistoryViewModel
import com.example.subtrack.viewmodel.profile.ProfileViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionDetailViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionFormViewModel
import com.example.subtrack.viewmodel.subscription.SubscriptionViewModel

// Factory semua ViewModel. Dipakai di layar: viewModel(factory = AppViewModelProvider.Factory)
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { LoginViewModel(subTrackApplication().container.authRepository) }
        initializer { RegisterViewModel(subTrackApplication().container.authRepository) }
        initializer { SessionViewModel(subTrackApplication().container.authRepository) }

        // Dashboard (user dan admin)
        initializer {
            val container = subTrackApplication().container
            DashboardViewModel(container.dashboardRepository, container.subscriptionRepository)
        }

        // Profil (user dan admin)
        initializer { ProfileViewModel(subTrackApplication().container.authRepository) }

        // Katalog layanan (admin)
        initializer { CatalogViewModel(subTrackApplication().container.serviceRepository) }
        initializer {
            // SavedStateHandle berisi argumen navigasi (id layanan saat mode ubah)
            ServiceFormViewModel(createSavedStateHandle(), subTrackApplication().container.serviceRepository)
        }

        // Langganan (user)
        initializer {
            // PaymentRepository dan CsvExporter dipakai untuk ekspor laporan CSV
            val container = subTrackApplication().container
            SubscriptionViewModel(container.subscriptionRepository, container.paymentRepository, container.csvExporter)
        }
        initializer {
            // SavedStateHandle berisi argumen navigasi (id langganan).
            // PaymentRepository dan ProofPhotoStorage dipakai untuk menghapus foto bukti saat langganan dihapus.
            val container = subTrackApplication().container
            SubscriptionDetailViewModel(
                createSavedStateHandle(),
                container.subscriptionRepository,
                container.paymentRepository,
                container.proofPhotoStorage
            )
        }
        initializer {
            // SavedStateHandle berisi id langganan saat mode ubah; daftar layanan dari ServiceRepository
            val container = subTrackApplication().container
            SubscriptionFormViewModel(createSavedStateHandle(), container.subscriptionRepository, container.serviceRepository)
        }

        // Pembayaran (user)
        initializer {
            // SavedStateHandle berisi id langganan dari rute detail langganan
            val container = subTrackApplication().container
            PaymentHistoryViewModel(createSavedStateHandle(), container.paymentRepository, container.proofPhotoStorage)
        }
        initializer {
            // SavedStateHandle berisi id langganan dan id pembayaran (mode ubah)
            val container = subTrackApplication().container
            PaymentFormViewModel(
                createSavedStateHandle(),
                container.paymentRepository,
                container.subscriptionRepository,
                container.proofPhotoStorage
            )
        }

        // Grup patungan (user)
        initializer { GroupViewModel(subTrackApplication().container.groupRepository) }
        initializer {
            // SavedStateHandle berisi argumen navigasi (id grup)
            GroupDetailViewModel(createSavedStateHandle(), subTrackApplication().container.groupRepository)
        }
        initializer {
            // SavedStateHandle berisi id grup saat mode ubah; pilihan layanan dan langganan dari repository masing-masing
            val container = subTrackApplication().container
            GroupFormViewModel(
                createSavedStateHandle(),
                container.groupRepository,
                container.serviceRepository,
                container.subscriptionRepository
            )
        }

        // Anggota grup patungan (user)
        initializer {
            // SavedStateHandle berisi id grup dari rute detail grup
            MemberListViewModel(createSavedStateHandle(), subTrackApplication().container.memberRepository)
        }
        initializer {
            // SavedStateHandle berisi id grup dan id anggota (mode ubah).
            // GroupRepository dipakai untuk membaca total biaya grup, batas atas iuran.
            val container = subTrackApplication().container
            MemberFormViewModel(createSavedStateHandle(), container.memberRepository, container.groupRepository)
        }
    }
}

// Mengambil instance SubTrackApplication dari CreationExtras untuk mengakses AppContainer
fun CreationExtras.subTrackApplication(): SubTrackApplication =
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SubTrackApplication
