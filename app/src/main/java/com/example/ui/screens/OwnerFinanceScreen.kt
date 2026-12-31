package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.GymMember
import com.example.data.PaymentRecord
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.WarmSilver

@Composable
fun OwnerFinanceScreen(
    members: List<GymMember>,
    payments: List<PaymentRecord>,
    onCollectFee: (GymMember, Long, String) -> Unit,
    onSharePdfReceipt: (PaymentRecord) -> Unit,
) {
    val s = LocalStrings.current
    var payMember by remember { mutableStateOf<GymMember?>(null) }

    val totalRevenue = payments.filter { it.status == "PAID" }.sumOf { it.amountInr }
    val pendingFees = members.sumOf { it.dueAmountInr }
    val dueMembers = members.filter { it.dueAmountInr > 0L }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = s.monthlyRevenue,
                    value = FormatUtils.formatInr(totalRevenue),
                    subtitle = "${payments.size} receipts",
                    icon = Icons.Default.AccountBalanceWallet,
                    accent = EmeraldActive,
                    modifier = Modifier.weight(1f)
                )
                KpiTile(
                    title = s.pendingFees,
                    value = FormatUtils.formatInr(pendingFees),
                    subtitle = "${dueMembers.size} members",
                    icon = Icons.Default.ReceiptLong,
                    accent = CrimsonAlert,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (dueMembers.isNotEmpty()) {
            item {
                Text("Pending Fee Dues", style = MaterialTheme.typography.titleMedium, color = BrightGold)
            }
            items(dueMembers, key = { "due_${it.id}" }) { m ->
                LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.fullName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${m.planName} • Due ${FormatUtils.formatInr(m.dueAmountInr)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAlert
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LuxuryGold,
                            modifier = Modifier.clickable { payMember = m }
                        ) {
                            Text(
                                text = s.collectFee,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text("Payment History & PDF Receipts", style = MaterialTheme.typography.titleMedium)
        }

        if (payments.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.ReceiptLong,
                    title = s.noDataYet,
                    subtitle = "Collect a fee to generate official black & gold PDF receipts."
                )
            }
        } else {
            items(payments, key = { it.id }) { p ->
                LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.memberName, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.width(8.dp))
                                StatusBadge(status = p.paymentMethod)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${p.planName} • ${p.receiptNo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSilver
                            )
                            Text(
                                FormatUtils.formatDateTime(p.paidEpochMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSilver
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                FormatUtils.formatInr(p.amountInr),
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldActive,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldContainer,
                                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { onSharePdfReceipt(p) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, null, tint = BrightGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.shareReceipt, style = MaterialTheme.typography.labelSmall, color = BrightGold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }

    payMember?.let { m ->
        CollectFeeDialog(
            member = m,
            onDismiss = { payMember = null },
            onConfirm = { amt, method ->
                onCollectFee(m, amt, method)
                payMember = null
            }
        )
    }
}
