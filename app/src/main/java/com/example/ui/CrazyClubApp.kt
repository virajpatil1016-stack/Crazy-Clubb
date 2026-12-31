package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutFromApp
import com.example.core.AppLanguage
import com.example.core.LanguagePreferences
import com.example.core.LocalStrings
import com.example.core.NotificationHelper
import com.example.core.PdfReceiptHelper
import com.example.core.stringsFor
import com.example.data.GymRepository
import com.example.data.PaymentRecord
import com.example.data.UserRole
import com.example.ui.components.LanguageToggleChip
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GymSetupScreen
import com.example.ui.screens.MemberPanelScreen
import com.example.ui.screens.OwnerAttendanceScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.OwnerFinanceScreen
import com.example.ui.screens.OwnerMembersScreen
import com.example.ui.screens.OwnerStudioScreen
import com.example.ui.theme.BrightGold
import com.example.ui.theme.CrazyClubTheme
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.MutedBronze
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.OnGold
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarmSilver
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@Composable
fun CrazyClubApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val langPrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val currentLang by langPrefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val localized = remember(currentLang) { stringsFor(currentLang) }

    CrazyClubTheme(isMarathi = currentLang == AppLanguage.MR) {
        CompositionLocalProvider(LocalStrings provides localized) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    currentLanguage = currentLang,
                    onLanguageChange = { newLang -> scope.launch { langPrefs.setLanguage(newLang) } },
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                )
            } else {
                key(user.uid) {
                    val vm: CrazyClubViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(
                                    app.getString(R.string.firestore_database_id)
                                )
                                CrazyClubViewModel(
                                    repository = GymRepository(db, Firebase.auth),
                                    currentUserId = user.uid,
                                    userEmail = user.email.orEmpty(),
                                    userDisplayName = user.displayName.orEmpty(),
                                    isEmailVerified = user.isEmailVerified
                                )
                            }
                        }
                    )
                    AuthenticatedShell(
                        vm = vm,
                        currentLanguage = currentLang,
                        onLanguageChange = { newLang ->
                            scope.launch { langPrefs.setLanguage(newLang) }
                            vm.saveLanguageToCloud(newLang.code)
                        }
                    )
                }
            }
        }
    }
}

private data class OwnerNavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun AuthenticatedShell(
    vm: CrazyClubViewModel,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedRole by vm.selectedRole.collectAsStateWithLifecycle()
    val gymsState by vm.myGyms.collectAsStateWithLifecycle()
    val activeGym by vm.activeGym.collectAsStateWithLifecycle()
    val membersState by vm.members.collectAsStateWithLifecycle()
    val plansState by vm.plans.collectAsStateWithLifecycle()
    val trainersState by vm.trainers.collectAsStateWithLifecycle()
    val paymentsState by vm.payments.collectAsStateWithLifecycle()
    val attendanceState by vm.attendance.collectAsStateWithLifecycle()
    val workoutsState by vm.workouts.collectAsStateWithLifecycle()
    val notifsState by vm.notifications.collectAsStateWithLifecycle()
    val myTicketsState by vm.myTickets.collectAsStateWithLifecycle()
    val adminGymsState by vm.allGymsAdmin.collectAsStateWithLifecycle()
    val adminTicketsState by vm.allTicketsAdmin.collectAsStateWithLifecycle()
    val toastMsg by vm.message.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    var ownerTab by remember { mutableIntStateOf(0) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(toastMsg) {
        val m = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        vm.clearMessage()
    }

    val doSignOut: () -> Unit = {
        signOutFromApp(credentialManager, scope)
    }

    val shareReceipt: (PaymentRecord) -> Unit = { payment ->
        val gym = activeGym
        if (gym != null) {
            PdfReceiptHelper.generateAndShareReceipt(
                context = context,
                gymName = gym.name,
                gymCity = gym.city,
                gymPhone = gym.phone,
                payment = payment
            ).onFailure {
                vm.postMessage("Could not generate PDF: ${it.localizedMessage}")
            }
        }
    }

    when (val gState = gymsState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(MatteBlack),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = LuxuryGold)
                    Spacer(Modifier.height(12.dp))
                    Text(s.loading, color = WarmSilver, style = MaterialTheme.typography.bodyMedium)
                }
            }
            return
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize().background(MatteBlack).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(gState.message, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    TextButtonSignOut(s.logout, doSignOut)
                }
            }
            return
        }
        is UiState.Success -> {
            if (gState.data.isEmpty() && selectedRole != UserRole.ADMIN) {
                GymSetupScreen(
                    ownerName = vm.userDisplayName,
                    isBusy = isBusy,
                    currentLanguage = currentLanguage,
                    onLanguageChange = onLanguageChange,
                    onCreateGym = { name, city, addr, phone, logoUri, preset, tier, loadDemo ->
                        vm.createGym(name, city, addr, phone, logoUri, preset, tier, loadDemo)
                    },
                    onSignOut = doSignOut
                )
                return
            }
        }
    }

    val gym = activeGym
    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val plans = (plansState as? UiState.Success)?.data.orEmpty()
    val trainers = (trainersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
    val workouts = (workoutsState as? UiState.Success)?.data.orEmpty()
    val notifs = (notifsState as? UiState.Success)?.data.orEmpty()
    val myTickets = (myTicketsState as? UiState.Success)?.data.orEmpty()
    val adminGyms = (adminGymsState as? UiState.Success)?.data.orEmpty()
    val adminTickets = (adminTicketsState as? UiState.Success)?.data.orEmpty()

    val tabs = listOf(
        OwnerNavTab(s.tabDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        OwnerNavTab(s.tabMembers, Icons.Filled.Groups, Icons.Outlined.Groups),
        OwnerNavTab(s.tabAttendance, Icons.Filled.QrCodeScanner, Icons.Outlined.QrCodeScanner),
        OwnerNavTab(s.tabFinance, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
        OwnerNavTab(s.tabMore, Icons.Filled.Storefront, Icons.Outlined.Storefront),
    )

    Scaffold(
        containerColor = MatteBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (selectedRole) {
                                UserRole.ADMIN -> "CRAZY CLUB • ADMIN"
                                UserRole.MEMBER -> "CRAZY CLUB • MEMBER"
                                UserRole.OWNER -> gym?.name?.uppercase() ?: "CRAZY CLUB"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = BrightGold,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = vm.userEmail.ifBlank { vm.userDisplayName },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSilver,
                            maxLines = 1
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LanguageToggleChip(current = currentLanguage, onToggle = onLanguageChange)
                        IconButton(onClick = doSignOut, modifier = Modifier.testTag("sign_out_btn")) {
                            Icon(Icons.Default.Logout, contentDescription = s.logout, tint = WarmSilver)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Role Panel Switcher
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val roles = buildList {
                        add(UserRole.OWNER to s.roleOwner)
                        add(UserRole.MEMBER to s.roleMember)
                        if (vm.isSuperAdmin) add(UserRole.ADMIN to s.roleAdmin)
                    }
                    roles.forEach { (role, label) ->
                        val active = selectedRole == role
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) LuxuryGold else MatteBlack,
                            border = BorderStroke(1.dp, if (active) LuxuryGold else SubtleBorder),
                            modifier = Modifier
                                .clickable { vm.switchRole(role) }
                                .testTag("panel_${role.key}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) OnGold else WarmSilver,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedRole == UserRole.OWNER) {
                NavigationBar(
                    containerColor = ObsidianSurface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val selected = ownerTab == idx
                        NavigationBarItem(
                            selected = selected,
                            onClick = { ownerTab = idx },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.title
                                )
                            },
                            label = { Text(tab.title, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BrightGold,
                                selectedTextColor = BrightGold,
                                indicatorColor = GoldContainer,
                                unselectedIconColor = MutedBronze,
                                unselectedTextColor = MutedBronze
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(
                    if (selectedRole != UserRole.OWNER) Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    else Modifier
                )
        ) {
            Crossfade(targetState = selectedRole, label = "panel_switch") { role ->
                when (role) {
                    UserRole.ADMIN -> {
                        AdminPanelScreen(
                            allGyms = adminGyms,
                            tickets = adminTickets,
                            onUpdateGymStatus = { targetGym, tier, status ->
                                vm.updateGymSubscription(targetGym.id, tier, status)
                            },
                            onReplyTicket = { ticket, reply, status ->
                                vm.replyTicket(ticket.id, reply, status)
                            }
                        )
                    }
                    UserRole.MEMBER -> {
                        if (gym != null) {
                            val member = members.firstOrNull { it.memberUid == vm.currentUserId } ?: members.firstOrNull()
                            val trainer = trainers.firstOrNull { it.id == member?.assignedTrainerId } ?: trainers.firstOrNull()
                            MemberPanelScreen(
                                gym = gym,
                                member = member,
                                trainer = trainer,
                                workouts = workouts,
                                payments = payments,
                                attendance = attendance,
                                notifications = notifs,
                                onMarkQrAttendance = { m -> vm.logAttendance(gym.id, m, "QR") },
                                onSharePdfReceipt = shareReceipt,
                                onPayOnline = { m ->
                                    val amt = if (m.dueAmountInr > 0) m.dueAmountInr else m.feeAmountInr
                                    vm.recordPayment(gym.id, m.id, m.fullName, m.planName, amt, "RAZORPAY") { rec ->
                                        shareReceipt(rec)
                                    }
                                }
                            )
                        }
                    }
                    UserRole.OWNER -> {
                        if (gym != null) {
                            val notifyAction: (com.example.data.GymMember) -> Unit = { m ->
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                vm.sendReminder(gym.id, m) {
                                    NotificationHelper.showReminderNotification(
                                        context = context,
                                        title = "Crazy Club • Expiry Reminder",
                                        body = "${m.fullName} (${m.planName}) reminder logged."
                                    )
                                }
                            }
                            when (ownerTab) {
                                0 -> OwnerDashboardScreen(
                                    gym = gym,
                                    members = members,
                                    payments = payments,
                                    attendance = attendance,
                                    onSendReminder = notifyAction,
                                    onOpenMembers = { ownerTab = 1 },
                                    onOpenAttendance = { ownerTab = 2 },
                                    onOpenFinance = { ownerTab = 3 }
                                )
                                1 -> OwnerMembersScreen(
                                    members = members,
                                    plans = plans,
                                    trainers = trainers,
                                    onAddMember = { n, p, e, plan, paid, tr, split ->
                                        vm.addMember(gym.id, n, p, e, plan, paid, tr, split)
                                    },
                                    onUpdateMember = { id, n, p, e, planName, st, trName, split, due, paid ->
                                        vm.updateMember(gym.id, id, n, p, e, planName, st, trName, split, due, paid)
                                    },
                                    onDeleteMember = { vm.deleteMember(gym.id, it.id) },
                                    onSendReminder = notifyAction,
                                    onCollectFee = { m, amt, method ->
                                        vm.recordPayment(gym.id, m.id, m.fullName, m.planName, amt, method) { rec ->
                                            shareReceipt(rec)
                                        }
                                    }
                                )
                                2 -> OwnerAttendanceScreen(
                                    gym = gym,
                                    members = members,
                                    attendance = attendance,
                                    onCheckIn = { m, method -> vm.logAttendance(gym.id, m, method) }
                                )
                                3 -> OwnerFinanceScreen(
                                    members = members,
                                    payments = payments,
                                    onCollectFee = { m, amt, method ->
                                        vm.recordPayment(gym.id, m.id, m.fullName, m.planName, amt, method) { rec ->
                                            shareReceipt(rec)
                                        }
                                    },
                                    onSharePdfReceipt = shareReceipt
                                )
                                4 -> OwnerStudioScreen(
                                    gym = gym,
                                    plans = plans,
                                    trainers = trainers,
                                    notifications = notifs,
                                    tickets = myTickets,
                                    onUpdateGym = { n, c, a, ph, uri, pre ->
                                        vm.updateGymProfile(gym.id, n, c, a, ph, uri, pre)
                                    },
                                    onUpgradeSubscription = { tier, status ->
                                        vm.updateGymSubscription(gym.id, tier, status)
                                    },
                                    onAddPlan = { n, d, p, desc, f -> vm.addPlan(gym.id, n, d, p, desc, f) },
                                    onDeletePlan = { vm.deletePlan(gym.id, it) },
                                    onAddTrainer = { n, sp, ph, sh, ex -> vm.addTrainer(gym.id, n, sp, ph, sh, ex) },
                                    onDeleteTrainer = { vm.deleteTrainer(gym.id, it) },
                                    onMarkNotifRead = { vm.markNotificationRead(gym.id, it) },
                                    onRaiseTicket = { subj, msg, pri ->
                                        vm.createSupportTicket(gym.id, gym.name, subj, msg, pri)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextButtonSignOut(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GoldContainer,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = BrightGold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge
        )
    }
}
