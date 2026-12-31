package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.SaaSPlanTier
import com.example.ui.components.BrandImage
import com.example.ui.components.GoldButton
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedBronze
import com.example.ui.theme.OnGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver

@Composable
fun GymSetupScreen(
    ownerName: String,
    isBusy: Boolean,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onCreateGym: (
        name: String,
        city: String,
        address: String,
        phone: String,
        logoUri: String,
        logoPreset: String,
        tier: SaaSPlanTier,
        loadDemo: Boolean
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    var gymName by remember { mutableStateOf("Crazy Club Fitness") }
    var city by remember { mutableStateOf("Pune") }
    var address by remember { mutableStateOf("Baner High Street, Pune") }
    var phone by remember { mutableStateOf("+91 98220 00112") }
    var selectedTier by remember { mutableStateOf(SaaSPlanTier.PRO) }
    var loadDemo by remember { mutableStateOf(true) }
    var logoUri by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) logoUri = uri.toString()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LuxuryGold,
        unfocusedBorderColor = SubtleBorder,
        focusedLabelColor = BrightGold,
        unfocusedLabelColor = WarmSilver,
        cursorColor = LuxuryGold,
        focusedContainerColor = ElevatedCard,
        unfocusedContainerColor = ElevatedCard,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.createGymTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrightGold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LanguageToggleChip(current = currentLanguage, onToggle = onLanguageChange)
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.Default.Logout, contentDescription = s.logout, tint = WarmSilver)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Welcome, ${ownerName.ifBlank { "Owner" }} • Launch your isolated gym cloud workspace",
                style = MaterialTheme.typography.bodySmall,
                color = WarmSilver
            )

            Spacer(Modifier.height(20.dp))

            // Logo Upload Card (Zero-permission Photo Picker)
            LuxuryCard(goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MatteBlack,
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .size(72.dp)
                            .clickable {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("upload_logo_box")
                    ) {
                        if (logoUri.isNotBlank()) {
                            BrandImage(
                                model = logoUri,
                                contentDescription = "Gym Logo",
                                fallbackRes = R.drawable.img_gym_crest,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        } else {
                            BrandImage(
                                model = R.drawable.img_gym_crest,
                                contentDescription = "Default Gym Crest",
                                fallbackRes = R.drawable.img_gym_crest,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.gymProfileTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (logoUri.isNotBlank()) "Custom logo selected" else "Tap to pick your gym logo",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldContainer,
                            modifier = Modifier.clickable {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AddAPhoto, null, tint = BrightGold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.uploadLogo, style = MaterialTheme.typography.labelSmall, color = BrightGold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = gymName,
                onValueChange = { gymName = it; validationError = null },
                label = { Text(s.gymNameLabel) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("gym_name_input")
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it; validationError = null },
                    label = { Text(s.cityLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(s.phoneLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(s.addressLabel) },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.subscriptionTitle, style = MaterialTheme.typography.titleMedium)
                StatusBadge(status = "TRIAL")
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SaaSPlanTier.entries.forEach { tier ->
                    val selected = selectedTier == tier
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTier = tier }
                            .testTag("tier_${tier.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) GoldContainer else ElevatedCard,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) LuxuryGold else SubtleBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tier.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) BrightGold else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatInr(tier.monthlyInr),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) LuxuryGold else WarmSilver
                            )
                            Text(
                                text = "${tier.memberLimit} max",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedBronze
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LuxuryCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.loadDemoData, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Adds 6 Indian members, 3 plans, 3 trainers, payments & QR logs",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSilver
                        )
                    }
                    Switch(
                        checked = loadDemo,
                        onCheckedChange = { loadDemo = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnGold,
                            checkedTrackColor = LuxuryGold
                        )
                    )
                }
            }

            if (validationError != null) {
                Spacer(Modifier.height(10.dp))
                Text(validationError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(20.dp))

            GoldButton(
                text = s.startFreeTrial,
                loading = isBusy,
                icon = Icons.Default.CheckCircle,
                testTag = "create_gym_submit",
                onClick = {
                    if (gymName.trim().length < 2) {
                        validationError = "Please enter a gym name (min 2 chars)"
                    } else if (city.trim().isEmpty()) {
                        validationError = "Please enter your city"
                    } else {
                        onCreateGym(
                            gymName, city, address, phone, logoUri,
                            if (logoUri.isNotBlank()) "custom" else "crest",
                            selectedTier, loadDemo
                        )
                    }
                }
            )

            Spacer(Modifier.height(20.dp))
        }
    }
}
