package com.example.subtrack.view.navigation.route

import com.example.subtrack.R
import com.example.subtrack.viewmodel.member.MemberFormViewModel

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
