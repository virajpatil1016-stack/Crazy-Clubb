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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.AttendanceRecord
import com.example.data.Gym
import com.example.data.GymMember
import com.example.data.GymNotification
import com.example.data.PaymentRecord
import com.example.data.Trainer
import com.example.data.WorkoutDay
import com.example.ui.components.BrandImage
import com.example.ui.components.GoldButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun MemberPanelScreen(
    gym: Gym,
    member: GymMember?,
    trainer: Trainer?,
    workouts: List<WorkoutDay>,
    payments: List<PaymentRecord>,
    attendance: List<AttendanceRecord>,
    notifications: List<GymNotification>,
    onMarkQrAttendance: (GymMember) -> Unit,
    onSharePdfReceipt: (PaymentRecord) -> Unit,
    onPayOnline: (GymMember) -> Unit,
) {
    val s = LocalStrings.current
    val activeMember = member ?: return Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("No active member pass yet. Add a member in the Owner panel.", color = WarmSilver)
    }

    val daysLeft = FormatUtils.daysRemaining(activeMember.expiryEpochMs)
    val myAttendance = attendance.filter { it.memberId == activeMember.id }
    val myPayments = payments.filter { it.memberId == activeMember.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Digital Membership Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(BrightGold, DeepGold))),
                color = MatteBlack
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(GoldContainer, MatteBlack, GoldContainer.copy(alpha = 0.5f))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = gym.name.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(status = activeMember.status)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(activeMember.fullName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(activeMember.planName, style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(s.expiryDate, style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                                Text(
                                    text = FormatUtils.formatDate(activeMember.expiryEpochMs),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Days Left", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                                Text(
                                    text = if (daysLeft < 0) "Expired" else "$daysLeft days",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (daysLeft <= 7) BrightGold else EmeraldActive
                                )
                            }
                        }
                    }
                }
            }
        }

        // Member QR Attendance Pass
        item {
            LuxuryCard(goldBorder = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(s.myQrCode, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                    Spacer(Modifier.height(12.dp))
                    QrCodeCanvas(content = activeMember.qrToken, size = 190.dp)
                    Spacer(Modifier.height(10.dp))
                    Text(activeMember.qrToken, style = MaterialTheme.typography.labelLarge, color = LuxuryGold)
                    Text("${myAttendance.size} check-ins recorded", style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                    Spacer(Modifier.height(12.dp))
                    GoldButton(
                        text = "Instant QR Check-In",
                        icon = Icons.Default.CheckCircle,
                        onClick = { onMarkQrAttendance(activeMember) },
                        testTag = "member_self_checkin_btn"
                    )
                }
            }
        }

        // Quick Renew / Pay Due
        if (activeMember.dueAmountInr > 0L) {
            item {
                LuxuryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pending Membership Balance", style = MaterialTheme.typography.labelMedium, color = WarmSilver)
                            Text(FormatUtils.formatInr(activeMember.dueAmountInr), style = MaterialTheme.typography.headlineSmall, color = BrightGold)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LuxuryGold,
                            modifier = Modifier.clickable { onPayOnline(activeMember) }
                        ) {
                            Text(
                                s.payWithRazorpay,
                                style = MaterialTheme.typography.labelMedium,
                                color = MatteBlack,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Assigned Trainer Card
        if (trainer != null) {
            item {
                Text(s.assignedTrainer, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Spacer(Modifier.height(8.dp))
                LuxuryCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandImage(
                            model = R.drawable.img_trainer_portrait,
                            contentDescription = trainer.name,
                            fallbackRes = R.drawable.img_trainer_portrait,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trainer.name, style = MaterialTheme.typography.titleMedium)
                            Text(trainer.specialty, style = MaterialTheme.typography.bodySmall, color = BrightGold)
                            Text("${trainer.shift} • ${trainer.phone}", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, null, tint = BrightGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${trainer.rating} • ${trainer.experienceYears} yrs experience", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                            }
                        }
                    }
                }
            }
        }

        // Workout Schedule
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FitnessCenter, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.workoutSchedule, style = MaterialTheme.typography.titleMedium)
            }
        }
        items(workouts, key = { it.id }) { w ->
            LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, null, tint = BrightGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${w.dayName} — ${w.focus}", style = MaterialTheme.typography.titleSmall, color = BrightGold)
                    }
                    Text("${w.durationMins} min", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                }
                Spacer(Modifier.height(6.dp))
                Text(w.exercises, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
            }
        }

        // Payment History & PDF Receipts
        item {
            Text(s.tabPayments, style = MaterialTheme.typography.titleMedium, color = BrightGold)
        }
        items(myPayments, key = { it.id }) { p ->
            LuxuryCard(contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(p.planName, style = MaterialTheme.typography.titleSmall)
                        Text("${p.receiptNo} • ${FormatUtils.formatDate(p.paidEpochMs)}", style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(FormatUtils.formatInr(p.amountInr), style = MaterialTheme.typography.titleSmall, color = EmeraldActive, fontWeight = FontWeight.Bold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldContainer,
                            modifier = Modifier.clickable { onSharePdfReceipt(p) }
                        ) {
                            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.PictureAsPdf, s.shareReceipt, tint = BrightGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Notifications
        if (notifications.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.notificationsTitle, style = MaterialTheme.typography.titleMedium)
                }
            }
            items(notifications.take(4), key = { "mn_${it.id}" }) { n ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall, color = BrightGold)
                        Text(n.message, style = MaterialTheme.typography.bodySmall, color = WarmSilver)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}
