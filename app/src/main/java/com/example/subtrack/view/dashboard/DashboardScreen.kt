package com.example.subtrack.view.dashboard

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.subtrack.R
import com.example.subtrack.model.dto.AdminTotals
import com.example.subtrack.model.dto.Category
import com.example.subtrack.model.dto.CategorySpending
import com.example.subtrack.model.dto.DashboardData
import com.example.subtrack.model.dto.GroupStats
import com.example.subtrack.model.dto.PopularService
import com.example.subtrack.model.dto.Role
import com.example.subtrack.model.dto.SpendingStats
import com.example.subtrack.model.dto.SubscriptionStats
import com.example.subtrack.model.dto.UpcomingBill
import com.example.subtrack.util.BillUrgency
import com.example.subtrack.util.billUrgency
import com.example.subtrack.util.daysUntil
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.formatThousands
import com.example.subtrack.util.rupiahText
import com.example.subtrack.view.components.AppCard
import com.example.subtrack.view.components.BrandHeader
import com.example.subtrack.view.components.DashboardSkeleton
import com.example.subtrack.view.components.EmptyView
import com.example.subtrack.view.components.ErrorView
import com.example.subtrack.view.components.InfoRow
import com.example.subtrack.view.components.InitialAvatar
import com.example.subtrack.view.components.RefreshableFullContent
import com.example.subtrack.view.components.SubTrackTopAppBar
import com.example.subtrack.view.components.colorRes
import com.example.subtrack.view.components.rememberAppeared
import com.example.subtrack.view.components.text
import com.example.subtrack.view.theme.Motion
import com.example.subtrack.viewmodel.AppViewModelProvider
import com.example.subtrack.viewmodel.dashboard.DashboardUiState
import com.example.subtrack.viewmodel.dashboard.DashboardViewModel

// Tab Dashboard. Isi berbeda per role:
// USER  -> sapaan, ringkasan pengeluaran, pengeluaran per kategori, tagihan terdekat, ringkasan patungan
// ADMIN -> sapaan, total data aplikasi, layanan terpopuler
// nama = nama user dari sesi login. resultMessage = pesan dari layar detail yang dibuka lewat dashboard.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    role: Role,
    name: String,
    onSubscriptionDetail: (Int) -> Unit,
    onGoToGroups: () -> Unit,
    @StringRes resultMessage: Int?,
    onResultMessageHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Muat setiap kali tab tampil, supaya perubahan dari tab/layar lain langsung terlihat
    LaunchedEffect(Unit) {
        viewModel.onScreenShown()
    }

    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.receiveResult(resultMessage)
            onResultMessageHandled()
        }
    }

    // Snackbar sekali tampil, lalu pesan dihapus dari ViewModel
    val messageText = viewModel.message?.text()
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = { SubTrackTopAppBar(titleRes = R.string.menu_dashboard, showLogo = true, onBrand = true) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = viewModel.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            when (val state = viewModel.uiState) {
                is DashboardUiState.Loading -> DashboardSkeleton()
                is DashboardUiState.Error -> RefreshableFullContent {
                    ErrorView(message = state.message.text(), onRetry = viewModel::retry)
                }
                is DashboardUiState.Success -> DashboardContent(
                    // Role dari respons server diutamakan; role sesi sebagai cadangan
                    role = state.data.role ?: role,
                    name = name,
                    data = state.data,
                    categories = state.categories,
                    onSubscriptionDetail = onSubscriptionDetail,
                    onGoToGroups = onGoToGroups
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    role: Role,
    name: String,
    data: DashboardData,
    categories: Map<Int, Category>,
    onSubscriptionDetail: (Int) -> Unit,
    onGoToGroups: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Header selebar layar; bagian lain diberi jarak tepi lewat paddedItem
    LazyColumn(
        contentPadding = PaddingValues(bottom = dimensionResource(R.dimen.padding_medium)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            DashboardHeader(
                name = name,
                subtitleRes = if (role == Role.ADMIN) R.string.dashboard_subtitle_admin
                else R.string.dashboard_subtitle_user,
                monthlyEstimate = if (role == Role.USER) data.spending?.monthlyEstimate ?: 0 else null
            )
        }
        when (role) {
            Role.USER -> userDashboardContent(data, categories, onSubscriptionDetail, onGoToGroups)
            Role.ADMIN -> adminDashboardContent(data)
        }
    }
}

private fun LazyListScope.paddedItem(content: @Composable () -> Unit) {
    item {
        Box(modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.padding_medium))) { content() }
    }
}

// --- Dashboard USER ---

private fun LazyListScope.userDashboardContent(
    data: DashboardData,
    categories: Map<Int, Category>,
    onSubscriptionDetail: (Int) -> Unit,
    onGoToGroups: () -> Unit
) {
    // Bagian yang tidak dikirim server dianggap bernilai nol
    val subscription = data.subscriptions ?: SubscriptionStats()
    val spending = data.spending ?: SpendingStats()
    val group = data.groups ?: GroupStats()

    paddedItem { UserSummary(subscription = subscription, spending = spending) }

    paddedItem { SectionTitle(text = stringResource(R.string.label_per_category)) }
    paddedItem { PerCategoryCard(items = spending.byCategory) }

    paddedItem {
        SectionTitle(text = stringResource(R.string.format_upcoming_bills_days, DashboardViewModel.BILLING_DAYS))
    }
    paddedItem { BillCard(items = data.upcomingBills, categories = categories, onDetail = onSubscriptionDetail) }

    paddedItem { SectionTitle(text = stringResource(R.string.label_sharing_groups)) }
    paddedItem { GroupSharingCard(group = group, onClick = onGoToGroups) }
}

// Dua kartu kecil: dibayar bulan ini dan langganan aktif
@Composable
private fun UserSummary(
    subscription: SubscriptionStats,
    spending: SpendingStats,
    modifier: Modifier = Modifier
) {
    TwoCardRow(
        left = {
            StatCard(
                labelRes = R.string.label_paid_this_month,
                value = rupiahText(spending.paidThisMonth),
                modifier = it
            )
        },
        right = {
            StatCard(
                labelRes = R.string.label_active_subscriptions,
                value = formatThousands(subscription.active.toLong()),
                caption = stringResource(R.string.format_of_total, formatThousands(subscription.total.toLong())),
                modifier = it
            )
        },
        modifier = modifier
    )
}

// Bar horizontal pengeluaran per kategori. Bar terpanjang = kategori dengan pengeluaran terbesar.
@Composable
private fun PerCategoryCard(items: List<CategorySpending>, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        if (items.isEmpty()) {
            EmptyView(messageRes = R.string.empty_per_category, icon = Icons.Filled.BarChart)
            return@AppCard
        }
        val sorted = items.sortedByDescending { it.amount }
        val maxAmount = sorted.first().amount
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            sorted.forEach { CategoryBar(item = it, maxAmount = maxAmount) }
        }
    }
}

@Composable
private fun CategoryBar(item: CategorySpending, maxAmount: Long, modifier: Modifier = Modifier) {
    val barShape = RoundedCornerShape(dimensionResource(R.dimen.radius_small))
    // Nilai 0..1 panjang bar; maks 0 dianggap tidak ada pengeluaran
    val ratio = if (maxAmount <= 0) 0f else (item.amount.toFloat() / maxAmount).coerceIn(0f, 1f)
    // Bar "mengisi" dari 0 saat pertama tampil, dan bergerak halus saat nilainya berubah
    val animatedRatio by animateFloatAsState(
        targetValue = if (rememberAppeared()) ratio else 0f,
        animationSpec = Motion.spec(Motion.BAR_MS),
        label = "categoryBar"
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row {
            Text(
                text = stringResource(item.category.label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = rupiahText(item.amount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Jalur bar (latar) lalu isi bar selebar rasio, warna sesuai kategori
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(dimensionResource(R.dimen.chart_bar_height))
                .clip(barShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedRatio)
                    .fillMaxHeight()
                    .clip(barShape)
                    .background(colorResource(item.category.colorRes()))
            )
        }
    }
}

// Daftar tagihan dalam rentang hari ke depan; tap baris membuka detail langganan
@Composable
private fun BillCard(
    items: List<UpcomingBill>,
    categories: Map<Int, Category>,
    onDetail: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        if (items.isEmpty()) {
            EmptyView(
                message = stringResource(R.string.empty_upcoming_bills, DashboardViewModel.BILLING_DAYS),
                icon = Icons.Filled.EventAvailable
            )
            return@AppCard
        }
        items.forEachIndexed { index, bill ->
            if (index > 0) HorizontalDivider()
            // id tagihan = id langganan
            BillRow(bill = bill, category = categories[bill.id], onClick = { onDetail(bill.id) })
        }
    }
}

@Composable
private fun BillRow(
    bill: UpcomingBill,
    category: Category?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val days = daysUntil(bill.nextBillingDate)
    val daysLeft = days?.let { daysLeftText(it) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_small)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.cd_view_detail), onClick = onClick)
            .padding(dimensionResource(R.dimen.padding_medium))
    ) {
        InitialAvatar(name = bill.serviceName, category = category)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bill.serviceName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.format_plan_and_price, bill.planName, rupiahText(bill.price)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = displayDate(bill.nextBillingDate).ifBlank { stringResource(R.string.empty_value) },
                style = MaterialTheme.typography.labelLarge
            )
            if (days != null && daysLeft != null) {
                // Tagihan dekat diberi warna dan huruf lebih tebal supaya langsung terlihat
                Text(
                    text = daysLeft,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (billUrgency(days) != BillUrgency.NORMAL) FontWeight.SemiBold else null,
                    color = billUrgencyColor(billUrgency(days))
                )
            }
        }
        // Ikon penunjuk saja, aksi sudah dijelaskan onClickLabel
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// "Hari ini", "Besok", atau "N hari lagi"
@Composable
private fun daysLeftText(days: Long): String = when (days) {
    0L -> stringResource(R.string.label_today)
    1L -> stringResource(R.string.label_tomorrow)
    else -> stringResource(R.string.format_days_left, days.toInt())
}

// Merah = hari ini/besok, oranye = 2-3 hari lagi, selebihnya warna aksen biasa
@Composable
private fun billUrgencyColor(urgency: BillUrgency): Color = when (urgency) {
    BillUrgency.URGENT -> colorResource(R.color.bill_due_urgent)
    BillUrgency.SOON -> colorResource(R.color.bill_due_soon)
    BillUrgency.NORMAL -> MaterialTheme.colorScheme.primary
}

// Ringkasan patungan; tap kartu pindah ke tab Patungan
@Composable
private fun GroupSharingCard(group: GroupStats, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))) {
            InfoRow(labelRes = R.string.label_total_groups, value = formatThousands(group.total.toLong()))
            InfoRow(
                labelRes = R.string.label_unpaid_members,
                value = formatThousands(group.unpaidMembers.toLong())
            )
            InfoRow(
                labelRes = R.string.label_outstanding_dues,
                value = rupiahText(group.outstandingDues),
                showDivider = false
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen.padding_small))
            ) {
                Text(
                    text = stringResource(R.string.label_view_groups),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// --- Dashboard ADMIN ---

private fun LazyListScope.adminDashboardContent(data: DashboardData) {
    val total = data.totals ?: AdminTotals()

    paddedItem { AdminSummary(total = total) }

    paddedItem { SectionTitle(text = stringResource(R.string.label_popular_services)) }
    paddedItem { PopularServiceCard(items = data.popularServices) }
}

// Empat kartu: total user, layanan aktif dari total, total langganan, total grup
@Composable
private fun AdminSummary(total: AdminTotals, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = modifier.fillMaxWidth()
    ) {
        TwoCardRow(
            left = {
                StatCard(
                    labelRes = R.string.label_total_users,
                    value = formatThousands(total.users.toLong()),
                    modifier = it
                )
            },
            right = {
                StatCard(
                    labelRes = R.string.label_active_services,
                    value = formatThousands(total.activeServices.toLong()),
                    caption = stringResource(R.string.format_of_total, formatThousands(total.services.toLong())),
                    modifier = it
                )
            }
        )
        TwoCardRow(
            left = {
                StatCard(
                    labelRes = R.string.label_total_subscriptions,
                    value = formatThousands(total.subscriptions.toLong()),
                    modifier = it
                )
            },
            right = {
                StatCard(
                    labelRes = R.string.label_total_groups,
                    value = formatThousands(total.groups.toLong()),
                    modifier = it
                )
            }
        )
    }
}

// Daftar layanan dengan pelanggan terbanyak, diberi nomor urut
@Composable
private fun PopularServiceCard(items: List<PopularService>, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth()) {
        if (items.isEmpty()) {
            EmptyView(messageRes = R.string.empty_popular_services, icon = Icons.Filled.Star)
            return@AppCard
        }
        items.forEachIndexed { index, service ->
            if (index > 0) HorizontalDivider()
            PopularServiceRow(rank = index + 1, service = service)
        }
    }
}

@Composable
private fun PopularServiceRow(rank: Int, service: PopularService, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = modifier
            .fillMaxWidth()
            .padding(dimensionResource(R.dimen.padding_medium))
    ) {
        Text(
            text = stringResource(R.string.format_rank, rank),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = service.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(service.category.label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.format_subscriber_count, service.subscriptionCount),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

// --- Komponen bersama dashboard ---

// Sapaan di header biru gelap. monthlyEstimate = angka utama dashboard user; null untuk admin.
@Composable
private fun DashboardHeader(
    name: String,
    @StringRes subtitleRes: Int,
    monthlyEstimate: Long?,
    modifier: Modifier = Modifier
) {
    BrandHeader(modifier = modifier) {
        Text(
            text = stringResource(R.string.format_greeting, name),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(subtitleRes),
            style = MaterialTheme.typography.bodyMedium
        )
        if (monthlyEstimate != null) {
            Text(
                text = stringResource(R.string.label_monthly_estimate),
                style = MaterialTheme.typography.labelLarge,
                color = colorResource(R.color.logo_green),
                modifier = Modifier.padding(top = dimensionResource(R.dimen.padding_medium))
            )
            Text(
                text = stringResource(R.string.format_per_month, rupiahText(monthlyEstimate)),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(top = dimensionResource(R.dimen.padding_small))
    )
}

// Dua kartu berdampingan dengan lebar dan tinggi sama
@Composable
private fun TwoCardRow(
    left: @Composable (Modifier) -> Unit,
    right: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_medium)),
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        left(Modifier.weight(1f).fillMaxHeight())
        right(Modifier.weight(1f).fillMaxHeight())
    }
}

// Kartu satu angka statistik: label, nilai besar, dan keterangan opsional
@Composable
private fun StatCard(
    @StringRes labelRes: Int,
    value: String,
    modifier: Modifier = Modifier,
    caption: String? = null
) {
    AppCard(modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_extra_small)),
            modifier = Modifier.padding(dimensionResource(R.dimen.padding_medium))
        ) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (caption != null) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
