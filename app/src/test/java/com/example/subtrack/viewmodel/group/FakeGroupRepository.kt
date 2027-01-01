package com.example.subtrack.viewmodel.group

import com.example.subtrack.model.dto.BillingCycle
import com.example.subtrack.model.dto.Group
import com.example.subtrack.model.dto.GroupRequest
import com.example.subtrack.model.dto.GroupSummary
import com.example.subtrack.model.dto.UpdateGroupRequest
import com.example.subtrack.model.repository.ApiResult
import com.example.subtrack.model.repository.GroupRepository
import kotlinx.coroutines.delay

// Repository palsu: mencatat kata kunci yang diminta dan yang selesai (tidak dibatalkan)
class FakeGroupRepository : GroupRepository {
    var groups = listOf(GROUP)
    var responseDelayMs = 0L
    var newPeriodResult: ApiResult<Group> = ApiResult.Success(GROUP.copy(summary = GroupSummary(memberCount = 2)))
    var newPeriodCalls = 0
    var detail = GROUP
    var saveResult: ApiResult<Group> = ApiResult.Success(GROUP)
    val addRequests = mutableListOf<GroupRequest>()
    val updateRequests = mutableListOf<UpdateGroupRequest>()
    val queries = mutableListOf<String?>()
    val completed = mutableListOf<String?>()

    override suspend fun groupList(q: String?): ApiResult<List<Group>> {
        queries += q
        delay(responseDelayMs)
        completed += q
        return ApiResult.Success(groups)
    }

    override suspend fun groupDetail(id: Int): ApiResult<Group> = ApiResult.Success(detail)

    override suspend fun startNewPeriod(id: Int): ApiResult<Group> {
        newPeriodCalls++
        delay(responseDelayMs)
        return newPeriodResult
    }

    override suspend fun addGroup(request: GroupRequest): ApiResult<Group> {
        addRequests += request
        delay(responseDelayMs)
        return saveResult
    }

    override suspend fun updateGroup(id: Int, request: UpdateGroupRequest): ApiResult<Group> {
        updateRequests += request
        return saveResult
    }

    override suspend fun deleteGroup(id: Int): ApiResult<Unit> = ApiResult.Success(Unit)

    companion object {
        val GROUP = Group(
            id = 1,
            serviceId = 1,
            name = "Netflix Keluarga",
            totalCost = 186_000,
            billingCycle = BillingCycle.BULANAN,
            dueDay = 5,
            maxMembers = 4,
            summary = GroupSummary(memberCount = 2, paidCount = 1, collected = 46_500, remaining = 139_500)
        )
    }
}
