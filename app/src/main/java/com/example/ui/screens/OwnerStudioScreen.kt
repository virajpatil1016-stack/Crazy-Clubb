package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.Gym
import com.example.data.GymNotification
import com.example.data.MembershipPlan
import com.example.data.SaaSPlanTier
import com.example.data.SupportTicket
import com.example.data.Trainer
import com.example.ui.components.BrandImage
import com.example.ui.components.GoldButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun OwnerStudioScreen(
    gym: Gym,
    plans: List<MembershipPlan>,
    trainers: List<Trainer>,
    notifications: List<GymNotification>,
    tickets: List<SupportTicket>,
    onUpdateGym: (name: String, city: String, address: String, phone: String, logoUri: String, preset: String) -> Unit,
    onUpgradeSubscription: (SaaSPlanTier, String) -> Unit,
    onAddPlan: (String, Long, Long, String, String) -> Unit,
    onDeletePlan: (String) -> Unit,
    onAddTrainer: (String, String, String, String, Long) -> Unit,
    onDeleteTrainer: (String) -> Unit,
    onMarkNotifRead: (String) -> Unit,
    onRaiseTicket: (String, String, String) -> Unit,
) {
    val s = LocalStrings.current
    var showAddPlan by remember { mutableStateOf(false) }
    var showAddTrainer by remember { mutableStateOf(false) }
    var showEditGym by remember { mutableStateOf(false) }
    var showTicketDialog by remember { mutableStateOf(false) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            onUpdateGym(gym.name, gym.city, gym.address, gym.phone, uri.toString(), "custom")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gym Profile & Branding
        item {
            LuxuryCard(goldBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LuxuryGold),
                        modifier = Modifier
                            .size(60.dp)
                            .clickable { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        BrandImage(
                            model = gym.logoUri.ifBlank { R.drawable.img_gym_crest },
                            contentDescription = "Gym Logo",
                            fallbackRes = R.drawable.img_gym_crest,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(gym.name, style = MaterialTheme.typography.titleLarge)
                        Text("${gym.city} • ${gym.phone}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                        Text("Code: ${gym.gymCode}", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldContainer,
                        modifier = Modifier.clickable { showEditGym = true }
                    ) {
                        Text("Edit", style = MaterialTheme.typography.labelMedium, color = BrightGold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MatteBlack,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.clickable { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AddAPhoto, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.uploadLogo, style = MaterialTheme.typography.labelMedium, color = BrightGold)
                    }
                }
            }
        }

        // SaaS Subscription Plans
        item {
            LuxuryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WorkspacePremium, null, tint = BrightGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.subscriptionTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    StatusBadge(status = gym.subscriptionStatus)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Active: ${gym.planTier} (${FormatUtils.formatInr(gym.monthlyFeeInr)}/mo) • Valid until ${FormatUtils.formatDate(gym.trialEndsEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmSilver
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SaaSPlanTier.entries.forEach { tier ->
                        val active = gym.planTier == tier.name
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) GoldContainer else MatteBlack,
                            border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) LuxuryGold else SubtleBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onUpgradeSubscription(tier, "ACTIVE") }
                        ) {
                            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(tier.displayName, style = MaterialTheme.typography.labelLarge, color = if (active) BrightGold else MaterialTheme.colorScheme.onSurface)
                                Text(FormatUtils.formatInr(tier.monthlyInr), style = MaterialTheme.typography.labelMedium, color = LuxuryGold)
                                Text("${tier.memberLimit} max", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                            }
                        }
                    }
                }
            }
        }

        // Membership Plans
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${s.plansTitle} (${plans.size})", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldContainer,
                    modifier = Modifier.clickable { showAddPlan = true }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Text(s.addPlan, style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                }
            }
        }
        items(plans, key = { it.id }) { p ->
            LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text("${p.durationDays} days • ${p.features.ifBlank { p.description }}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(FormatUtils.formatInr(p.priceInr), style = MaterialTheme.typography.titleMedium, color = BrightGold, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { onDeletePlan(p.id) }) {
                            Icon(Icons.Default.DeleteOutline, "Delete plan", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Trainers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${s.trainersTitle} (${trainers.size})", style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GoldContainer,
                    modifier = Modifier.clickable { showAddTrainer = true }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Text(s.addTrainer, style = MaterialTheme.typography.labelSmall, color = BrightGold)
                    }
                }
            }
        }
        items(trainers, key = { it.id }) { t ->
            LuxuryCard(contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandImage(
                        model = R.drawable.img_trainer_portrait,
                        contentDescription = t.name,
                        fallbackRes = R.drawable.img_trainer_portrait,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.name, style = MaterialTheme.typography.titleSmall)
                        Text("${t.specialty} • ${t.shift}", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, null, tint = BrightGold, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("${t.rating} • ${t.experienceYears}y exp • ${t.activeClients} clients", style = MaterialTheme.typography.labelSmall, color = BrightGold)
                        }
                    }
                    IconButton(onClick = { onDeleteTrainer(t.id) }) {
                        Icon(Icons.Default.DeleteOutline, "Remove trainer", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Notifications Center
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Notifications, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("${s.notificationsTitle} (${notifications.size})", style = MaterialTheme.typography.titleMedium)
            }
        }
        items(notifications.take(5), key = { it.id }) { n ->
            LuxuryCard(
                goldBorder = !n.read,
                onClick = { if (!n.read) onMarkNotifRead(n.id) },
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall, color = if (!n.read) BrightGold else MaterialTheme.colorScheme.onSurface)
                    StatusBadge(status = n.category)
                }
                Spacer(Modifier.height(3.dp))
                Text(n.message, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
            }
        }

        // Support Tickets
        item {
            GoldButton(
                text = s.raiseTicket,
                icon = Icons.Default.SupportAgent,
                onClick = { showTicketDialog = true },
                testTag = "raise_ticket_btn"
            )
        }
        items(tickets, key = { it.id }) { tk ->
            LuxuryCard(contentPadding = PaddingValues(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tk.subject, style = MaterialTheme.typography.titleSmall)
                    StatusBadge(status = tk.status)
                }
                Text(tk.message, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                if (tk.adminReply.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Admin: ${tk.adminReply}", style = MaterialTheme.typography.labelSmall, color = EmeraldActive)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }

    if (showAddPlan) {
        var name by remember { mutableStateOf("") }
        var days by remember { mutableStateOf("30") }
        var price by remember { mutableStateOf("2000") }
        var features by remember { mutableStateOf("Strength, Cardio & Locker") }
        AlertDialog(
            onDismissRequest = { showAddPlan = false },
            containerColor = ElevatedCard,
            title = { Text(s.addPlan, color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Plan Name") }, singleLine = true)
                    OutlinedTextField(days, { days = it }, label = { Text("Duration (days)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(price, { price = it }, label = { Text("Price (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(features, { features = it }, label = { Text("Features") }, singleLine = true)
                }
            },
            dismissButton = { TextButton({ showAddPlan = false }) { Text(s.cancel, color = WarmSilver) } },
            confirmButton = {
                TextButton(enabled = name.length >= 2, onClick = {
                    onAddPlan(name, days.toLongOrNull() ?: 30L, price.toLongOrNull() ?: 1500L, "Membership tier", features)
                    showAddPlan = false
                }) { Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showAddTrainer) {
        var name by remember { mutableStateOf("") }
        var spec by remember { mutableStateOf("Strength & Conditioning") }
        var phone by remember { mutableStateOf("+91 ") }
        var shift by remember { mutableStateOf("Morning 6AM–11AM") }
        var exp by remember { mutableStateOf("4") }
        AlertDialog(
            onDismissRequest = { showAddTrainer = false },
            containerColor = ElevatedCard,
            title = { Text(s.addTrainer, color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(s.fullName) }, singleLine = true)
                    OutlinedTextField(spec, { spec = it }, label = { Text("Specialty") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text(s.phoneLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(shift, { shift = it }, label = { Text("Shift") }, singleLine = true)
                    OutlinedTextField(exp, { exp = it }, label = { Text("Experience (years)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            dismissButton = { TextButton({ showAddTrainer = false }) { Text(s.cancel, color = WarmSilver) } },
            confirmButton = {
                TextButton(enabled = name.length >= 2, onClick = {
                    onAddTrainer(name, spec, phone, shift, exp.toLongOrNull() ?: 2L)
                    showAddTrainer = false
                }) { Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showEditGym) {
        var gName by remember { mutableStateOf(gym.name) }
        var gCity by remember { mutableStateOf(gym.city) }
        var gAddr by remember { mutableStateOf(gym.address) }
        var gPhone by remember { mutableStateOf(gym.phone) }
        AlertDialog(
            onDismissRequest = { showEditGym = false },
            containerColor = ElevatedCard,
            title = { Text(s.gymProfileTitle, color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(gName, { gName = it }, label = { Text(s.gymNameLabel) }, singleLine = true)
                    OutlinedTextField(gCity, { gCity = it }, label = { Text(s.cityLabel) }, singleLine = true)
                    OutlinedTextField(gAddr, { gAddr = it }, label = { Text(s.addressLabel) }, singleLine = true)
                    OutlinedTextField(gPhone, { gPhone = it }, label = { Text(s.phoneLabel) }, singleLine = true)
                }
            },
            dismissButton = { TextButton({ showEditGym = false }) { Text(s.cancel, color = WarmSilver) } },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateGym(gName, gCity, gAddr, gPhone, gym.logoUri, gym.logoPreset)
                    showEditGym = false
                }) { Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold) }
            }
        )
    }

    if (showTicketDialog) {
        var subj by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTicketDialog = false },
            containerColor = ElevatedCard,
            title = { Text(s.raiseTicket, color = BrightGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subj, { subj = it }, label = { Text(s.subjectLabel) }, singleLine = true)
                    OutlinedTextField(msg, { msg = it }, label = { Text(s.messageLabel) }, maxLines = 4)
                }
            },
            dismissButton = { TextButton({ showTicketDialog = false }) { Text(s.cancel, color = WarmSilver) } },
            confirmButton = {
                TextButton(enabled = subj.length >= 2 && msg.length >= 2, onClick = {
                    onRaiseTicket(subj, msg, "HIGH")
                    showTicketDialog = false
                }) { Text(s.save, color = BrightGold, fontWeight = FontWeight.Bold) }
            }
        )
    }
}
