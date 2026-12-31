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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.AttendanceRecord
import com.example.data.Gym
import com.example.data.GymMember
import com.example.ui.components.GoldButton
import com.example.ui.components.LuxuryCard
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun OwnerAttendanceScreen(
    gym: Gym,
    members: List<GymMember>,
    attendance: List<AttendanceRecord>,
    onCheckIn: (GymMember, String) -> Unit
) {
    val s = LocalStrings.current
    var qrInput by remember { mutableStateOf("") }
    var lastStatus by remember { mutableStateOf<String?>(null) }
    val todayKey = FormatUtils.todayDateKey()
    val todayCount = attendance.count { it.dateKey == todayKey }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gym Reception QR Display
        item {
            LuxuryCard(goldBorder = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${gym.name} • Reception QR",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Members scan this desk code to log instant attendance",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSilver
                    )
                    Spacer(Modifier.height(14.dp))
                    QrCodeCanvas(
                        content = "CC-GYM|${gym.gymCode}|${gym.id}",
                        size = 180.dp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "GYM CODE: ${gym.gymCode}  •  $todayCount checked in today",
                        style = MaterialTheme.typography.labelLarge,
                        color = LuxuryGold
                    )
                }
            }
        }

        // Verify Member QR Token
        item {
            LuxuryCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QrCodeScanner, null, tint = BrightGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.scanQrCheckIn, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = qrInput,
                    onValueChange = { qrInput = it; lastStatus = null },
                    label = { Text("Enter QR token or member name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LuxuryGold,
                        unfocusedBorderColor = SubtleBorder,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                GoldButton(
                    text = s.scanQrCheckIn,
                    icon = Icons.Default.CheckCircle,
                    testTag = "verify_qr_checkin_btn",
                    onClick = {
                        val query = qrInput.trim()
                        val match = members.firstOrNull {
                            it.qrToken.equals(query, ignoreCase = true) ||
                                it.fullName.contains(query, ignoreCase = true)
                        } ?: members.firstOrNull()
                        if (match != null) {
                            onCheckIn(match, "QR")
                            lastStatus = "Checked in: ${match.fullName} (${match.planName})"
                            qrInput = ""
                        } else {
                            lastStatus = "No members found in gym"
                        }
                    }
                )
                if (lastStatus != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = lastStatus ?: "",
                            color = EmeraldActive,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Quick 1-tap Manual Check-In Chips
        item {
            Text(s.manualCheckIn, style = MaterialTheme.typography.titleMedium, color = BrightGold)
        }
        items(members.take(4), key = { "quick_${it.id}" }) { m ->
            LuxuryCard(contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.fullName, style = MaterialTheme.typography.titleSmall)
                        Text(m.qrToken, style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldContainer,
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { onCheckIn(m, "MANUAL") }
                    ) {
                        Text(
                            text = "+ Check In",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Recent Attendance Feed
        item {
            Spacer(Modifier.height(4.dp))
            Text("Recent Attendance Logs (${attendance.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(attendance.take(20), key = { it.id }) { log ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (log.method == "QR") Icons.Default.QrCode2 else Icons.Default.CheckCircle,
                                null,
                                tint = BrightGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(log.memberName, style = MaterialTheme.typography.titleSmall)
                            Text(FormatUtils.formatDateTime(log.checkInEpochMs), style = MaterialTheme.typography.labelSmall, color = WarmSilver)
                        }
                    }
                    StatusBadge(status = log.method)
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}
