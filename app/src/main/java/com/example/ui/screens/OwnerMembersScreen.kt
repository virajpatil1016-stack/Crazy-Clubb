package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.GymMember
import com.example.data.MembershipPlan
import com.example.data.Trainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LuxuryCard
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.OnGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun OwnerMembersScreen(
    members: List<GymMember>,
    plans: List<MembershipPlan>,
    trainers: List<Trainer>,
    onAddMember: (
        fullName: String,
        phone: String,
        email: String,
        plan: MembershipPlan?,
        paidAmount: Long,
        trainer: Trainer?,
        workoutSplit: String
    ) -> Unit,
    onUpdateMember: (
        memberId: String,
        fullName: String,
        phone: String,
        email: String,
        planName: String,
        status: String,
        trainerName: String,
        workoutSplit: String,
        dueInr: Long,
        paidInr: Long
    ) -> Unit,
    onDeleteMember: (GymMember) -> Unit,
    onSendReminder: (GymMember) -> Unit,
    onCollectFee: (GymMember, Long, String) -> Unit,
) {
    val s = LocalStrings.current
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<GymMember?>(null) }
    var qrMember by remember { mutableStateOf<GymMember?>(null) }
    var payMember by remember { mutableStateOf<GymMember?>(null) }

    val filtered = remember(members, search, filter) {
        members.filter { m ->
            val matchesFilter = filter == "ALL" || m.status.equals(filter, ignoreCase = true)
            val q = search.trim()
            val matchesQuery = q.isEmpty() ||
                m.fullName.contains(q, ignoreCase = true) ||
                m.phone.contains(q, ignoreCase = true) ||
                m.planName.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = LuxuryGold,
                contentColor = OnGold,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(s.addMember, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("add_member_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(s.searchMembers, color = WarmSilver) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = LuxuryGold) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuxuryGold,
                    unfocusedBorderColor = SubtleBorder,
                    focusedContainerColor = ElevatedCard,
                    unfocusedContainerColor = ElevatedCard,
                ),
                modifier = Modifier.fillMaxWidth().testTag("member_search_input")
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "${s.filterAll} (${members.size})",
                    "ACTIVE" to "${s.filterActive} (${members.count { it.status == "ACTIVE" }})",
                    "EXPIRING" to "${s.filterExpiring} (${members.count { it.status == "EXPIRING" }})",
                    "EXPIRED" to "${s.filterExpired} (${members.count { it.status == "EXPIRED" }})",
                ).forEach { (key, label) ->
                    val active = filter == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) GoldContainer else ElevatedCard,
                        border = BorderStroke(1.dp, if (active) LuxuryGold else SubtleBorder),
                        modifier = Modifier.clickable { filter = key }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) BrightGold else WarmSilver,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Default.Groups,
                    title = s.noDataYet,
                    subtitle = "Add your first gym member to start tracking fees and QR attendance.",
                    actionLabel = s.addMember,
                    onAction = { showAddDialog = true }
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { m ->
                        LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadge(status = m.status)
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "${m.phone} • ${m.planName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmSilver
                                    )
                                    Text(
                                        text = "${s.expiryDate}: ${FormatUtils.formatDate(m.expiryEpochMs)} • Coach: ${m.assignedTrainerName.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrightGold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (m.dueAmountInr > 0) "Due ${FormatUtils.formatInr(m.dueAmountInr)}" else "Paid",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (m.dueAmountInr > 0) CrimsonAlert else EmeraldActive
                                    )
                                    Text(
                                        text = "${FormatUtils.formatInr(m.paidAmountInr)}/${FormatUtils.formatInr(m.feeAmountInr)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSilver
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row {
                                    IconButton(onClick = { qrMember = m }) {
                                        Icon(Icons.Default.QrCode2, "QR Pass", tint = BrightGold, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { payMember = m }) {
                                        Icon(Icons.Default.Payments, s.collectFee, tint = EmeraldActive, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onSendReminder(m) }) {
                                        Icon(Icons.Default.NotificationsActive, s.sendReminder, tint = LuxuryGold, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingMember = m }) {
                                        Icon(Icons.Default.Edit, s.editMember, tint = WarmSilver, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteMember(m) }) {
                                        Icon(Icons.Default.DeleteOutline, s.deleteMember, tint = CrimsonAlert, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMemberDialog(
            plans = plans,
            trainers = trainers,
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, email, plan, paid, trainer, split ->
                onAddMember(name, phone, email, plan, paid, trainer, split)
                showAddDialog = false
            }
        )
    }

    editingMember?.let { m ->
        EditMemberDialog(
            member = m,
            onDismiss = { editingMember = null },
            onSave = { name, phone, email, status, split, due ->
                onUpdateMember(
                    m.id, name, phone, email, m.planName, status,
                    m.assignedTrainerName, split, due, m.paidAmountInr
                )
                editingMember = null
            }
        )
    }

    qrMember?.let { m ->
        AlertDialog(
            onDismissRequest = { qrMember = null },
            containerColor = ElevatedCard,
            title = { Text(m.fullName, color = BrightGold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    QrCodeCanvas(content = m.qrToken, size = 200.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(m.qrToken, style = MaterialTheme.typography.labelLarge, color = LuxuryGold)
                    Text("${m.planName} • Valid ${FormatUtils.formatDate(m.expiryEpochMs)}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                }
            },
            confirmButton = {
                TextButton(onClick = { qrMember = null }) {
                    Text("Close", color = BrightGold)
                }
            }
        )
    }

    payMember?.let { m ->
        CollectFeeDialog(
            member = m,
            onDismiss = { payMember = null },
            onConfirm = { amount, method ->
                onCollectFee(m, amount, method)
                payMember = null
            }
        )
    }
}

@Composable
private fun AddMemberDialog(
    plans: List<MembershipPlan>,
    trainers: List<Trainer>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, MembershipPlan?, Long, Trainer?, String) -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+91 ") }
    var email by remember { mutableStateOf("") }
    var split by remember { mutableStateOf("Push Pull Legs") }
    var selectedPlan by remember { mutableStateOf(plans.firstOrNull()) }
    var selectedTrainer by remember { mutableStateOf(trainers.firstOrNull()) }
    var paidStr by remember { mutableStateOf((plans.firstOrNull()?.priceInr ?: 1500L).toString()) }
    var planExpanded by remember { mutableStateOf(false) }
    var trainerExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text(s.addMember, color = BrightGold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) }, singleLine = true)
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it }, label = { Text(s.phoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true
                )
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.emailLabel) }, singleLine = true)

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MatteBlack,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth().clickable { planExpanded = true }
                    ) {
                        Text(
                            text = "Plan: ${selectedPlan?.name ?: "Monthly Gold"} (${FormatUtils.formatInr(selectedPlan?.priceInr ?: 1500L)})",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BrightGold
                        )
                    }
                    DropdownMenu(expanded = planExpanded, onDismissRequest = { planExpanded = false }) {
                        plans.forEach { p ->
                            DropdownMenuItem(
                                text = { Text("${p.name} — ${FormatUtils.formatInr(p.priceInr)}") },
                                onClick = {
                                    selectedPlan = p
                                    paidStr = p.priceInr.toString()
                                    planExpanded = false
                                }
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MatteBlack,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth().clickable { trainerExpanded = true }
                    ) {
                        Text(
                            text = "Trainer: ${selectedTrainer?.name ?: "Head Coach"}",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    DropdownMenu(expanded = trainerExpanded, onDismissRequest = { trainerExpanded = false }) {
                        trainers.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.name} (${t.specialty})") },
                                onClick = { selectedTrainer = t; trainerExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = paidStr, onValueChange = { paidStr = it }, label = { Text("Initial Paid (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                )
                OutlinedTextField(value = split, onValueChange = { split = it }, label = { Text("Workout Split") }, singleLine = true)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = WarmSilver) } },
        confirmButton = {
            TextButton(
                enabled = name.trim().length >= 2 && phone.trim().length >= 5,
                onClick = {
                    onSave(name, phone, email, selectedPlan, paidStr.toLongOrNull() ?: 0L, selectedTrainer, split)
                }
            ) { Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
private fun EditMemberDialog(
    member: GymMember,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long) -> Unit
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(member.fullName) }
    var phone by remember { mutableStateOf(member.phone) }
    var email by remember { mutableStateOf(member.email) }
    var split by remember { mutableStateOf(member.workoutSplit) }
    var due by remember { mutableStateOf(member.dueAmountInr.toString()) }
    var status by remember { mutableStateOf(member.status) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text(s.editMember, color = BrightGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(s.fullName) }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(s.phoneLabel) }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(s.emailLabel) }, singleLine = true)
                OutlinedTextField(value = split, onValueChange = { split = it }, label = { Text("Workout Split") }, singleLine = true)
                OutlinedTextField(
                    value = due, onValueChange = { due = it }, label = { Text("Due Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "EXPIRING", "EXPIRED").forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (status == st) GoldContainer else MatteBlack,
                            border = BorderStroke(1.dp, if (status == st) LuxuryGold else SubtleBorder),
                            modifier = Modifier.clickable { status = st }
                        ) {
                            Text(st, style = MaterialTheme.typography.labelSmall, color = if (status == st) BrightGold else WarmSilver, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = WarmSilver) } },
        confirmButton = {
            TextButton(onClick = { onSave(name, phone, email, status, split, due.toLongOrNull() ?: 0L) }) {
                Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun CollectFeeDialog(
    member: GymMember,
    onDismiss: () -> Unit,
    onConfirm: (Long, String) -> Unit
) {
    val s = LocalStrings.current
    var amount by remember { mutableStateOf((if (member.dueAmountInr > 0) member.dueAmountInr else member.feeAmountInr).toString()) }
    var method by remember { mutableStateOf("RAZORPAY") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = { Text("${s.collectFee} • ${member.fullName}", color = BrightGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Plan: ${member.planName} • Pending: ${FormatUtils.formatInr(member.dueAmountInr)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(s.amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(s.paymentMethod, style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("RAZORPAY", "UPI", "CASH", "CARD").forEach { m ->
                        val active = method == m
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) GoldContainer else MatteBlack,
                            border = BorderStroke(1.dp, if (active) LuxuryGold else SubtleBorder),
                            modifier = Modifier.clickable { method = m }
                        ) {
                            Text(
                                m,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) BrightGold else WarmSilver,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
                if (method == "RAZORPAY") {
                    Text(
                        text = "Razorpay Sandbox Mode • Generates verified PDF receipt immediately. Set RAZORPAY_KEY_ID in Secrets for live capture.",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuxuryGold
                    )
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel, color = WarmSilver) } },
        confirmButton = {
            TextButton(
                enabled = (amount.toLongOrNull() ?: 0L) > 0L,
                onClick = { onConfirm(amount.toLongOrNull() ?: 0L, method) }
            ) { Text(s.payWithRazorpay, color = BrightGold, fontWeight = FontWeight.Bold) }
        }
    )
}
