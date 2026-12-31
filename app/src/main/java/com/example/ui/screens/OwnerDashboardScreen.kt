package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.AttendanceRecord
import com.example.data.Gym
import com.example.data.GymMember
import com.example.data.PaymentRecord
import com.example.ui.components.BrandImage
import com.example.ui.components.GoldBarChart
import com.example.ui.components.KpiTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun OwnerDashboardScreen(
    gym: Gym,
    members: List<GymMember>,
    payments: List<PaymentRecord>,
    attendance: List<AttendanceRecord>,
    onSendReminder: (GymMember) -> Unit,
    onOpenMembers: () -> Unit,
    onOpenAttendance: () -> Unit,
    onOpenFinance: () -> Unit,
) {
    val s = LocalStrings.current
    var reportPeriod by remember { mutableStateOf("Weekly") }

    val totalMembers = members.size
    val activeCount = members.count { it.status == "ACTIVE" }
    val expiringList = members.filter { it.status == "EXPIRING" || it.status == "EXPIRED" }
    val totalRevenue = payments.filter { it.status == "PAID" }.sumOf { it.amountInr }
    val pendingFees = members.sumOf { it.dueAmountInr }
    val todayKey = FormatUtils.todayDateKey()
    val todayCheckIns = attendance.count { it.dateKey == todayKey }

    val (chartValues, chartLabels) = remember(reportPeriod, attendance, payments) {
        when (reportPeriod) {
            "Daily" -> listOf(3f, 7f, 12f, 9f, 14f, 6f) to listOf("6A", "8A", "10A", "4P", "6P", "8P")
            "Monthly" -> listOf(
                (totalRevenue * 0.65f).coerceAtLeast(1500f),
                (totalRevenue * 0.78f).coerceAtLeast(2200f),
                (totalRevenue * 0.85f).coerceAtLeast(2800f),
                (totalRevenue.toFloat()).coerceAtLeast(3500f)
            ) to listOf("W1", "W2", "W3", "W4")
            else -> listOf(4f, 6f, 5f, 8f, 7f, 9f, todayCheckIns.coerceAtLeast(3).toFloat()) to
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Gym Hero Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Brush.linearGradient(listOf(BrightGold, SubtleBorder)))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    BrandImage(
                        model = R.drawable.img_hero_gym,
                        contentDescription = gym.name,
                        fallbackRes = R.drawable.img_hero_gym,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MatteBlack.copy(alpha = 0.92f), MatteBlack.copy(alpha = 0.45f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, LuxuryGold),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    BrandImage(
                                        model = gym.logoUri.ifBlank { R.drawable.img_gym_crest },
                                        contentDescription = "Gym Logo",
                                        fallbackRes = R.drawable.img_gym_crest,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = gym.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${gym.city} • Code: ${gym.gymCode}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold
                                    )
                                }
                            }
                            StatusBadge(status = gym.subscriptionStatus)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(s.monthlyRevenue, style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                                Text(
                                    text = FormatUtils.formatInr(totalRevenue),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BrightGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LuxuryGold,
                                modifier = Modifier.clickable(onClick = onOpenAttendance)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, null, tint = MatteBlack, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "QR Check-In",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MatteBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (2 x 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = s.totalMembers,
                        value = totalMembers.toString(),
                        subtitle = "$activeCount ${s.activeMembers}",
                        icon = Icons.Default.Groups,
                        accent = LuxuryGold,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenMembers)
                    )
                    KpiTile(
                        title = s.pendingFees,
                        value = FormatUtils.formatInr(pendingFees),
                        subtitle = "${members.count { it.dueAmountInr > 0 }} due",
                        icon = Icons.Default.PendingActions,
                        accent = CrimsonAlert,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenFinance)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = s.todayCheckIns,
                        value = todayCheckIns.toString(),
                        subtitle = "${attendance.size} total logs",
                        icon = Icons.Default.QrCodeScanner,
                        accent = EmeraldActive,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenAttendance)
                    )
                    KpiTile(
                        title = s.expiringSoon,
                        value = expiringList.size.toString(),
                        subtitle = "Action needed",
                        icon = Icons.Default.AccountBalanceWallet,
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f).clickable(onClick = onOpenMembers)
                    )
                }
            }
        }

        // Interactive Report Card
        item {
            LuxuryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.TrendingUp, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.reportsTitle, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Daily" to s.daily, "Weekly" to s.weekly, "Monthly" to s.monthly).forEach { (key, label) ->
                        val active = reportPeriod == key
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) GoldContainer else MatteBlack,
                            border = BorderStroke(1.dp, if (active) LuxuryGold else SubtleBorder),
                            modifier = Modifier.clickable { reportPeriod = key }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) BrightGold else WarmSilver,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                GoldBarChart(values = chartValues, labels = chartLabels)
            }
        }

        // Expiry Alerts Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.expiringSoon, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Text("${expiringList.size}", style = MaterialTheme.typography.labelLarge, color = WarmSilver)
            }
        }

        if (expiringList.isEmpty()) {
            item {
                LuxuryCard {
                    Text(
                        text = "All memberships are up to date!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldActive
                    )
                }
            }
        } else {
            items(expiringList, key = { it.id }) { member ->
                val days = FormatUtils.daysRemaining(member.expiryEpochMs)
                LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(member.fullName, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(status = member.status)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${member.planName} • ${if (days < 0) "${-days}d overdue" else "${days}d left"} • Due ${FormatUtils.formatInr(member.dueAmountInr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilver
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = GoldContainer,
                            modifier = Modifier
                                .clickable { onSendReminder(member) }
                        ) {
                            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = s.sendReminder,
                                    tint = BrightGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
