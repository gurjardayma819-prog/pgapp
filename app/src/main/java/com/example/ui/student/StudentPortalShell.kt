package com.example.ui.student

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FeeNotification
import com.example.data.model.FoodMenuDay
import com.example.data.model.LeaveRequest
import com.example.data.model.PgAnnouncement
import com.example.data.model.PgBrandInfo
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.notifications.NotificationHelper
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InstagramFollowButton
import com.example.ui.components.LeaveStatusPill
import com.example.ui.components.PgPhotoGallerySection
import com.example.ui.components.PgTourVideoCard
import com.example.ui.components.PgVisitingCardBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.openInstagramPage
import com.example.ui.components.openPhoneDialer
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalThemePalette
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.TileAmber
import com.example.ui.theme.TileAmberBg
import com.example.ui.theme.TileIndigo
import com.example.ui.theme.TileIndigoBg
import com.example.ui.theme.TileRose
import com.example.ui.theme.TileRoseBg
import com.example.ui.theme.TileTeal
import com.example.ui.theme.TileTealBg
import com.example.ui.viewmodel.StudentViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class StudentNavTab(val icon: ImageVector) {
    HOME(Icons.Default.Home),
    FEES(Icons.Default.Payments),
    COMPLAINTS(Icons.Default.ReportProblem),
    NOTICES(Icons.Default.Notifications),
    PROFILE(Icons.Default.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPortalShell(
    session: UserSession,
    viewModel: StudentViewModel,
    language: AppLanguage,
    isDarkTheme: Boolean,
    openRegistrationInitially: Boolean,
    isAdminPreview: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onExitAdminPreview: () -> Unit,
    onSignOut: () -> Unit
) {
    if (isAdminPreview) {
        BackHandler { onExitAdminPreview() }
    }

    val context = LocalContext.current
    val copy = AppCopy.get(LocalAppLanguage.current)
    val tenantsState by viewModel.tenantsState.collectAsStateWithLifecycle()
    val feeRecordsState by viewModel.feeRecordsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val leaveRequestsState by viewModel.leaveRequestsState.collectAsStateWithLifecycle()
    val foodMenuState by viewModel.foodMenuState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var currentTab by remember(openRegistrationInitially) {
        mutableStateOf(if (openRegistrationInitially) StudentNavTab.PROFILE else StudentNavTab.HOME)
    }
    var notifPermissionGranted by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> notifPermissionGranted = granted }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    LaunchedEffect(tenantsState, feeRecordsState) {
        val tenants = (tenantsState as? UiState.Success)?.data
        val fees = (feeRecordsState as? UiState.Success)?.data
        if (tenants != null && fees != null) {
            viewModel.checkAndSyncMonthlyReminders(context.applicationContext, tenants, fees)
        }
    }

    val tenant = (tenantsState as? UiState.Success)?.data?.firstOrNull()
    val settings = (settingsState as? UiState.Success)?.data ?: PgSettings()
    val unreadCount = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data?.count { !it.readFlag } ?: 0
    }

    fun tabLabel(tab: StudentNavTab): String = when (tab) {
        StudentNavTab.HOME -> copy.tabHome
        StudentNavTab.FEES -> copy.tabFees
        StudentNavTab.COMPLAINTS -> copy.tabComplaints
        StudentNavTab.NOTICES -> copy.tabNotices
        StudentNavTab.PROFILE -> copy.tabProfile
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text("${copy.pgName} • ${tabLabel(currentTab)}", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    actions = {
                        if (isAdminPreview) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onExitAdminPreview)
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin", tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Admin", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        IconButton(onClick = onOpenThemePicker, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Palette, contentDescription = "Themes", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onToggleLanguage, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Translate, contentDescription = "Language")
                        }
                        IconButton(onClick = onToggleDarkTheme, modifier = Modifier.size(44.dp)) {
                            Icon(if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Theme")
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.size(44.dp).testTag("student_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StudentNavTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == StudentNavTab.NOTICES && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(tab.icon, contentDescription = tabLabel(tab))
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tabLabel(tab))
                                    }
                                },
                                label = { Text(tabLabel(tab)) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail {
                        StudentNavTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (tab == StudentNavTab.NOTICES && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(tab.icon, contentDescription = tabLabel(tab))
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tabLabel(tab))
                                    }
                                },
                                label = { Text(tabLabel(tab)) }
                            )
                        }
                    }
                }

                when (currentTab) {
                    StudentNavTab.HOME -> StudentHomeTab(
                        session = session,
                        tenant = tenant,
                        isAdminPreview = isAdminPreview,
                        foodMenuState = foodMenuState,
                        leaveRequestsState = leaveRequestsState,
                        settings = settings,
                        notifPermissionGranted = notifPermissionGranted,
                        onExitAdminPreview = onExitAdminPreview,
                        onEnableNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onGoToFees = { currentTab = StudentNavTab.FEES },
                        onGoToComplaints = { currentTab = StudentNavTab.COMPLAINTS },
                        onGoToNotices = { currentTab = StudentNavTab.NOTICES },
                        onGoToProfile = { currentTab = StudentNavTab.PROFILE },
                        onSubmitLeave = { t, from, to, reason ->
                            viewModel.submitLeaveRequest(t, from, to, reason)
                        }
                    )
                    StudentNavTab.FEES -> StudentFeesTab(
                        feeRecordsState = feeRecordsState,
                        settings = settings,
                        onSubmitPaymentRef = { id, method, ref, notes ->
                            viewModel.submitUpiPaymentRef(id, method, ref, notes)
                        }
                    )
                    StudentNavTab.COMPLAINTS -> StudentComplaintsTab(
                        tenant = tenant,
                        complaintsState = complaintsState,
                        onSubmitComplaint = { t, cat, desc, uri ->
                            viewModel.submitComplaint(t, cat, desc, uri)
                        }
                    )
                    StudentNavTab.NOTICES -> StudentAlertsTab(
                        notificationsState = notificationsState,
                        announcementsState = announcementsState,
                        onMarkRead = { viewModel.markAsRead(it) }
                    )
                    StudentNavTab.PROFILE -> StudentProfileTab(
                        session = session,
                        tenant = tenant,
                        isBusy = isBusy,
                        openInEditModeInitially = openRegistrationInitially,
                        onSaveKyc = { name, father, mother, phone, pPhone, addr, city, inst, aadhaar, aUri, pUri, emerg, room, join ->
                            viewModel.registerOrUpdateKyc(
                                existingTenant = tenant,
                                studentName = name,
                                fatherName = father,
                                motherName = mother,
                                phone = phone,
                                parentPhone = pPhone,
                                permanentAddress = addr,
                                homeCityState = city,
                                instituteOrCompany = inst,
                                rawAadhaar = aadhaar,
                                aadhaarPhotoUri = aUri,
                                passportPhotoUri = pUri,
                                emergencyContact = emerg,
                                preferredRoom = room,
                                joiningDate = join
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentHomeTab(
    session: UserSession,
    tenant: PgTenant?,
    isAdminPreview: Boolean,
    foodMenuState: UiState<List<FoodMenuDay>>,
    leaveRequestsState: UiState<List<LeaveRequest>>,
    settings: PgSettings,
    notifPermissionGranted: Boolean,
    onExitAdminPreview: () -> Unit,
    onEnableNotifications: () -> Unit,
    onGoToFees: () -> Unit,
    onGoToComplaints: () -> Unit,
    onGoToNotices: () -> Unit,
    onGoToProfile: () -> Unit,
    onSubmitLeave: (PgTenant, String, String, String) -> Unit
) {
    val copy = AppCopy.get(LocalAppLanguage.current)
    val palette = LocalThemePalette.current
    var showLeaveDialog by remember { mutableStateOf(false) }

    val todayKey = remember {
        SimpleDateFormat("EEEE", Locale.US).format(Calendar.getInstance().time).uppercase()
    }
    val todayMenu = remember(foodMenuState, todayKey) {
        (foodMenuState as? UiState.Success)?.data?.firstOrNull {
            it.dayOfWeek.equals(todayKey, ignoreCase = true)
        }
    }
    val leaves = (leaveRequestsState as? UiState.Success)?.data ?: emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Prominent Admin Switch Banner if Owner/Admin is previewing Student mode
        if (isAdminPreview) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = palette.secondary),
                    modifier = Modifier.fillMaxWidth().clickable { onExitAdminPreview() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Owner Admin Access Active", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Tap here to open PG Admin Dashboard", color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Surface(shape = CircleShape, color = Color.White) {
                            Text("Open Admin", color = palette.secondary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }

        // Vibrant Greeting & Room Banner
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(colors = listOf(palette.primary, palette.secondary)))
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Namaste, ${tenant?.studentName ?: session.displayName}!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (tenant != null) "Room ${tenant.roomNumber} • ${tenant.bedLabel}"
                                    else "Complete Student Entry & KYC Form",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            if (tenant != null) {
                                StatusPill(
                                    text = if (tenant.entryFee == 0L || tenant.entryFeePaid) "ENTRY PAID" else "ENTRY DUE",
                                    containerColor = if (tenant.entryFee == 0L || tenant.entryFeePaid) StatusPaidBg else StatusPendingBg,
                                    contentColor = if (tenant.entryFee == 0L || tenant.entryFeePaid) StatusPaid else StatusPending
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (tenant != null) {
                            Surface(color = Color.White.copy(alpha = 0.18f), shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Monthly Rent", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                                        Text(formatInr(tenant.monthlyRent), color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    }
                                    Text("Due Date: ${tenant.dueDayOfMonth}th", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            Button(
                                onClick = onGoToProfile,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = palette.primary),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Text("Complete Entry Form", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Colorful Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickTile(Icons.Default.Payments, copy.tabFees, TileRose, TileRoseBg, Modifier.weight(1f), onGoToFees)
                QuickTile(Icons.Default.ReportProblem, copy.tabComplaints, TileAmber, TileAmberBg, Modifier.weight(1f), onGoToComplaints)
                QuickTile(Icons.Default.Notifications, copy.tabNotices, TileIndigo, TileIndigoBg, Modifier.weight(1f), onGoToNotices)
                QuickTile(Icons.Default.Person, copy.tabProfile, TileTeal, TileTealBg, Modifier.weight(1f), onGoToProfile)
            }
        }

        if (!notifPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Enable Fee & Menu Reminders", style = MaterialTheme.typography.titleMedium)
                            Text("Get automatic alerts 3 days before every month's due date.", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = onEnableNotifications) { Text("Allow") }
                    }
                }
            }
        }

        // Colorful Today's Food Menu
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.RestaurantMenu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("${copy.todaysMenu} ($todayKey)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    MealBadgeRow(copy.breakfast, todayMenu?.breakfast?.ifBlank { "Poha / Paratha & Tea" } ?: "Poha / Paratha & Tea", TileAmber, TileAmberBg)
                    MealBadgeRow(copy.lunch, todayMenu?.lunch?.ifBlank { "Dal, Sabzi, Roti, Rice & Salad" } ?: "Dal, Sabzi, Roti, Rice & Salad", TileRose, TileRoseBg)
                    MealBadgeRow(copy.snacks, todayMenu?.snacks?.ifBlank { "Evening Tea & Biscuits" } ?: "Evening Tea & Biscuits", TileIndigo, TileIndigoBg)
                    MealBadgeRow(copy.dinner, todayMenu?.dinner?.ifBlank { "Seasonal Veg, Dal, Roti & Sweet" } ?: "Seasonal Veg, Dal, Roti & Sweet", TileTeal, TileTealBg)
                }
            }
        }

        // Leave / Outing Requests
        if (tenant != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(8.dp))
                                Text(copy.requestLeave, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = { showLeaveDialog = true }) { Text("Apply") }
                        }
                        if (leaves.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            leaves.take(3).forEach { req ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${req.fromDate} → ${req.toDate}", style = MaterialTheme.typography.labelLarge)
                                        Text(req.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    LeaveStatusPill(status = req.parsedStatus())
                                }
                            }
                        }
                    }
                }
            }
        }

        // PG Rules, Warden Contact Info, Call 9799717929 & Instagram
        item {
            val context = LocalContext.current
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Rule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text(copy.pgRulesContact, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Warden: ${settings.wardenName} (${settings.wardenPhone})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text("Booking / Helpline: ${PgBrandInfo.PRIMARY_PHONE_FORMATTED}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Address: ${settings.pgAddress}", style = MaterialTheme.typography.bodyMedium)
                    Text(settings.pgRulesText, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openPhoneDialer(context, PgBrandInfo.PRIMARY_PHONE) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("home_call_pg_button")
                        ) {
                            Text("Call ${PgBrandInfo.PRIMARY_PHONE}", maxLines = 1)
                        }
                        InstagramFollowButton(
                            onClick = { openInstagramPage(context) },
                            label = PgBrandInfo.INSTAGRAM_HANDLE,
                            modifier = Modifier.weight(1f).testTag("home_instagram_button")
                        )
                    }
                }
            }
        }

        // PG Tour Video, Photo Gallery & Visiting Card
        item {
            PgTourVideoCard()
        }

        item {
            PgPhotoGallerySection()
        }

        item {
            PgVisitingCardBanner()
        }
    }

    if (showLeaveDialog && tenant != null) {
        var fromDate by remember { mutableStateOf("") }
        var toDate by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(copy.requestLeave) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(fromDate, { fromDate = it }, label = { Text("From Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(toDate, { toDate = it }, label = { Text("To Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason / Destination *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (fromDate.isNotBlank() && toDate.isNotBlank() && reason.trim().length >= 3) {
                        onSubmitLeave(tenant, fromDate, toDate, reason)
                        showLeaveDialog = false
                    }
                }) { Text("Send Request") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(fg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun MealBadgeRow(label: String, items: String, fg: Color, bg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(105.dp))
            Text(items, color = Color(0xFF23182B), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun StudentAlertsTab(
    notificationsState: UiState<List<FeeNotification>>,
    announcementsState: UiState<List<PgAnnouncement>>,
    onMarkRead: (String) -> Unit
) {
    val personalAlerts = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val broadcasts = (announcementsState as? UiState.Success)?.data ?: emptyList()

    if (notificationsState is UiState.Loading && announcementsState is UiState.Loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    if (personalAlerts.isEmpty() && broadcasts.isEmpty()) {
        Box(Modifier.padding(16.dp)) {
            EmptyStateCard(
                icon = Icons.Default.NotificationsActive,
                title = "All Caught Up",
                subtitle = "PG holidays, food menu updates, events, and fee reminders appear here in real time."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (personalAlerts.isNotEmpty()) {
            item { Text("Personal Fee Reminders", style = MaterialTheme.typography.titleMedium) }
            items(personalAlerts, key = { "p_${it.id}" }) { alert ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (alert.readFlag) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth().clickable { if (!alert.readFlag) onMarkRead(alert.id) }
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            if (alert.readFlag) Icons.Default.CheckCircle else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (alert.readFlag) StatusPaid else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(alert.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                            Text("${alert.parsedType().label} • ${alert.billingMonth}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (broadcasts.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("PG Announcements & Updates", style = MaterialTheme.typography.titleMedium)
            }
            items(broadcasts, key = { "b_${it.id}" }) { notice ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(notice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(notice.message, style = MaterialTheme.typography.bodyMedium)
                            Text(notice.parsedType().label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
