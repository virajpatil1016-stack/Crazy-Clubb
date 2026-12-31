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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.Gym
import com.example.data.SaaSPlanTier
import com.example.data.SupportTicket
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GoldBarChart
import com.example.ui.components.KpiTile
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun AdminPanelScreen(
    allGyms: List<Gym>,
    tickets: List<SupportTicket>,
    onUpdateGymStatus: (Gym, SaaSPlanTier, String) -> Unit,
    onReplyTicket: (SupportTicket, String, String) -> Unit,
) {
    val s = LocalStrings.current
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    val activeGyms = allGyms.count { it.subscriptionStatus == "ACTIVE" || it.subscriptionStatus == "TRIAL" }
    val inactiveGyms = allGyms.size - activeGyms
    val mrr = allGyms.filter { it.subscriptionStatus == "ACTIVE" }.sumOf { it.monthlyFeeInr }
    val openTickets = tickets.count { it.status != "RESOLVED" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = s.mrrTitle,
                        value = FormatUtils.formatInr(mrr),
                        subtitle = "${allGyms.count { it.subscriptionStatus == "ACTIVE" }} paid",
                        icon = Icons.Default.CurrencyRupee,
                        accent = BrightGold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = s.registeredGyms,
                        value = allGyms.size.toString(),
                        subtitle = "$activeGyms active",
                        icon = Icons.Default.Business,
                        accent = EmeraldActive,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiTile(
                        title = s.inactiveGyms,
                        value = inactiveGyms.toString(),
                        subtitle = "Paused / Expired",
                        icon = Icons.Default.PauseCircle,
                        accent = CrimsonAlert,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = s.supportTickets,
                        value = openTickets.toString(),
                        subtitle = "Open queue",
                        icon = Icons.Default.SupportAgent,
                        accent = LuxuryGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Platform Growth Trend
        item {
            LuxuryCard {
                Text("SaaS MRR Trend (INR)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                GoldBarChart(
                    values = listOf(12f, 18f, 25f, 32f, 44f, (mrr / 1000f).coerceAtLeast(15f)),
                    labels = listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                )
            }
        }

        item {
            Text("${s.registeredGyms} (${allGyms.size})", style = MaterialTheme.typography.titleMedium, color = BrightGold)
        }

        if (allGyms.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Business,
                    title = "No registered gyms yet",
                    subtitle = "Gyms created by owners will appear here in real time."
                )
            }
        } else {
            items(allGyms, key = { it.id }) { gym ->
                val tier = SaaSPlanTier.fromName(gym.planTier)
                LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(gym.name, style = MaterialTheme.typography.titleMedium)
                            Text("${gym.city} • Code ${gym.gymCode}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                            Text(
                                "Tier: ${tier.displayName} (${FormatUtils.formatInr(gym.monthlyFeeInr)}/mo) • Exp: ${FormatUtils.formatDate(gym.trialEndsEpochMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold
                            )
                        }
                        StatusBadge(status = gym.subscriptionStatus)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isActive = gym.subscriptionStatus == "ACTIVE"
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldContainer,
                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f)),
                            modifier = Modifier.clickable {
                                onUpdateGymStatus(gym, tier, if (isActive) "INACTIVE" else "ACTIVE")
                            }
                        ) {
                            Text(
                                text = if (isActive) "Set Inactive" else "Activate",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        SaaSPlanTier.entries.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (gym.planTier == t.name) LuxuryGold else ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.clickable { onUpdateGymStatus(gym, t, "ACTIVE") }
                            ) {
                                Text(
                                    t.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gym.planTier == t.name) MaterialTheme.colorScheme.onPrimary else WarmSilver,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("${s.supportTickets} (${tickets.size})", style = MaterialTheme.typography.titleMedium, color = BrightGold)
        }
        items(tickets, key = { it.id }) { tk ->
            LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${tk.gymName}: ${tk.subject}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    StatusBadge(status = tk.status)
                }
                Spacer(Modifier.height(4.dp))
                Text(tk.message, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                if (tk.adminReply.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Reply: ${tk.adminReply}", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                }
                if (tk.status != "RESOLVED") {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldContainer,
                        modifier = Modifier.clickable { replyingTicket = tk }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.replyTicket, style = MaterialTheme.typography.labelSmall, color = BrightGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    replyingTicket?.let { tk ->
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            containerColor = ElevatedCard,
            title = { Text("Reply: ${tk.subject}", color = BrightGold) },
            text = {
                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("Support Reply") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = { TextButton({ replyingTicket = null }) { Text(s.cancel, color = WarmSilver) } },
            confirmButton = {
                TextButton(enabled = reply.trim().length >= 2, onClick = {
                    onReplyTicket(tk, reply, "RESOLVED")
                    replyingTicket = null
                }) { Text(s.confirm, color = BrightGold, fontWeight = FontWeight.Bold) }
            }
        )
    }
}
