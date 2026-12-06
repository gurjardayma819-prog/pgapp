package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FeeType
import com.example.data.model.PgSettings
import com.example.data.model.PgTenant
import com.example.data.model.UiState
import com.example.data.model.UserSession
import com.example.ui.i18n.AppCopy
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.LocalThemePalette
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.launch

private enum class AdminSection(val title: String, val icon: ImageVector, val inBottomNav: Boolean) {
    DASHBOARD("Dashboard", Icons.Default.Analytics, true),
    STUDENTS("Students", Icons.Default.Apartment, true),
    FEES("Fees & Reports", Icons.Default.ReceiptLong, true),
    COMPLAINTS("Complaints", Icons.Default.ReportProblem, true),
    NOTICES("Notification Center", Icons.Default.Campaign, false),
    MENU("Food Menu", Icons.Default.RestaurantMenu, false),
    LEAVES("Leave Requests", Icons.Default.FlightTakeoff, false),
    USERS("User Roles", Icons.Default.ManageAccounts, false),
    SETTINGS("PG Rules & Settings", Icons.Default.Settings, false),
    LOGS("Audit Logs", Icons.Default.History, false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalShell(
    session: UserSession,
    viewModel: AdminViewModel,
    language: AppLanguage,
    isDarkTheme: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onSwitchToStudentPreview: () -> Unit,
    onSignOut: () -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val tenantsState by viewModel.tenantsState.collectAsStateWithLifecycle()
    val feeRecordsState by viewModel.feeRecordsState.collectAsStateWithLifecycle()
    val complaintsState by viewModel.complaintsState.collectAsStateWithLifecycle()
    val leaveRequestsState by viewModel.leaveRequestsState.collectAsStateWithLifecycle()
    val foodMenuState by viewModel.foodMenuState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val adminLogsState by viewModel.adminLogsState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val analytics by viewModel.analyticsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val copy = AppCopy.get(LocalAppLanguage.current)
    val palette = LocalThemePalette.current
    var currentSection by remember { mutableStateOf(AdminSection.DASHBOARD) }
    var showAddEditTenant by remember { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<PgTenant?>(null) }
    var kycDetailTenant by remember { mutableStateOf<PgTenant?>(null) }
    var paymentTarget by remember { mutableStateOf<Pair<PgTenant, FeeType>?>(null) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var notificationPreselectTenant by remember { mutableStateOf<PgTenant?>(null) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    if (currentSection != AdminSection.DASHBOARD) {
        BackHandler { currentSection = AdminSection.DASHBOARD }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }

    val settings = (settingsState as? UiState.Success)?.data ?: PgSettings()
    val allTenants = (tenantsState as? UiState.Success)?.data ?: emptyList()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(palette.secondary, palette.primary)))
                        .padding(20.dp)
                ) {
                    Text(copy.pgName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("${copy.adminPanel} • ${session.email}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    AdminSection.entries.forEach { sec ->
                        NavigationDrawerItem(
                            selected = currentSection == sec,
                            onClick = {
                                currentSection = sec
                                scope.launch { drawerState.close() }
                            },
                            icon = { Icon(sec.icon, contentDescription = null) },
                            label = { Text(sec.title) },
                            badge = {
                                if (sec == AdminSection.COMPLAINTS && analytics.openComplaintsCount > 0) {
                                    Badge { Text("${analytics.openComplaintsCount}") }
                                } else if (sec == AdminSection.LEAVES && analytics.pendingLeavesCount > 0) {
                                    Badge { Text("${analytics.pendingLeavesCount}") }
                                }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSwitchToStudentPreview()
                        },
                        icon = { Icon(Icons.Default.Preview, contentDescription = null) },
                        label = { Text("Student Portal View") },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                        label = { Text("Sign Out") },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Default.Menu, contentDescription = "Admin Menu")
                            }
                        },
                        title = { Text("${copy.adminPanel} • ${currentSection.title}") },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                        actions = {
                            IconButton(onClick = onOpenThemePicker, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.Palette, contentDescription = "Themes", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = onToggleLanguage, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.Translate, contentDescription = "Language")
                            }
                            IconButton(onClick = onToggleDarkTheme, modifier = Modifier.size(44.dp)) {
                                Icon(if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Theme")
                            }
                            IconButton(onClick = onSignOut, modifier = Modifier.size(44.dp).testTag("admin_sign_out_button")) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AdminSection.entries.filter { it.inBottomNav }.forEach { tab ->
                                val shortLabel = when (tab) {
                                    AdminSection.DASHBOARD -> copy.adminDashboard
                                    AdminSection.STUDENTS -> copy.adminStudents
                                    AdminSection.FEES -> copy.adminFees
                                    AdminSection.COMPLAINTS -> copy.adminComplaints
                                    else -> tab.title
                                }
                                NavigationBarItem(
                                    selected = currentSection == tab,
                                    onClick = { currentSection = tab },
                                    icon = {
                                        if (tab == AdminSection.COMPLAINTS && analytics.openComplaintsCount > 0) {
                                            BadgedBox(badge = { Badge { Text("${analytics.openComplaintsCount}") } }) {
                                                Icon(tab.icon, contentDescription = shortLabel)
                                            }
                                        } else {
                                            Icon(tab.icon, contentDescription = shortLabel)
                                        }
                                    },
                                    label = { Text(shortLabel) },
                                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (useRail) {
                        NavigationRail {
                            AdminSection.entries.filter { it.inBottomNav }.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentSection == tab,
                                    onClick = { currentSection = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.title) },
                                    label = { Text(tab.title) }
                                )
                            }
                        }
                    }

                    when (currentSection) {
                        AdminSection.DASHBOARD -> AdminDashboardScreen(
                            analytics = analytics,
                            currentBillingMonth = viewModel.currentBillingMonth,
                            feeRecordsState = feeRecordsState,
                            isBusy = isBusy,
                            onGenerateMonthlyRentAndNotify = { viewModel.generateMonthlyRentAndNotify() },
                            onAddStudentQuick = {
                                editingTenant = null
                                showAddEditTenant = true
                            },
                            onSendNoticeQuick = {
                                notificationPreselectTenant = null
                                showNotificationDialog = true
                            },
                            onNavigateToMenu = { currentSection = AdminSection.MENU },
                            onNavigateToFees = { currentSection = AdminSection.FEES },
                            onNavigateToResidents = { currentSection = AdminSection.STUDENTS },
                            onNavigateToComplaints = { currentSection = AdminSection.COMPLAINTS }
                        )
                        AdminSection.STUDENTS -> AdminResidentsScreen(
                            tenantsState = tenantsState,
                            feeRecordsState = feeRecordsState,
                            currentBillingMonth = viewModel.currentBillingMonth,
                            onAddTenantClick = {
                                editingTenant = null
                                showAddEditTenant = true
                            },
                            onViewKycClick = { kycDetailTenant = it },
                            onEditTenantClick = { tenant ->
                                editingTenant = tenant
                                showAddEditTenant = true
                            },
                            onDeleteTenantClick = { viewModel.deleteTenant(it) },
                            onRecordPaymentClick = { tenant, feeType -> paymentTarget = tenant to feeType },
                            onSendAlertClick = { tenant ->
                                notificationPreselectTenant = tenant
                                showNotificationDialog = true
                            }
                        )
                        AdminSection.FEES -> AdminLedgerScreen(
                            feeRecordsState = feeRecordsState,
                            currentBillingMonth = viewModel.currentBillingMonth
                        )
                        AdminSection.COMPLAINTS -> AdminComplaintsScreen(
                            complaintsState = complaintsState,
                            onUpdateComplaint = { c, s, r -> viewModel.updateComplaint(c, s, r) }
                        )
                        AdminSection.NOTICES -> AdminNotificationCenterScreen(
                            announcementsState = announcementsState,
                            onOpenBroadcastComposer = {
                                notificationPreselectTenant = null
                                showNotificationDialog = true
                            }
                        )
                        AdminSection.MENU -> AdminMenuEditorScreen(
                            foodMenuState = foodMenuState,
                            isBusy = isBusy,
                            onSaveMenuDay = { d, b, l, s, dn -> viewModel.saveMenuDay(d, b, l, s, dn) }
                        )
                        AdminSection.LEAVES -> AdminLeaveRequestsScreen(
                            leaveRequestsState = leaveRequestsState,
                            onUpdateLeave = { req, status, note -> viewModel.updateLeave(req, status, note) }
                        )
                        AdminSection.USERS -> AdminUsersScreen(
                            usersState = usersState,
                            currentAdminUid = session.uid,
                            isBusy = isBusy,
                            onUpdateUser = { user, role, status -> viewModel.updateUserRoleAndStatus(user, role, status) }
                        )
                        AdminSection.SETTINGS -> AdminPgSettingsScreen(
                            settingsState = settingsState,
                            isBusy = isBusy,
                            onSaveSettings = { viewModel.savePgSettings(it) }
                        )
                        AdminSection.LOGS -> AdminLogsScreen(logsState = adminLogsState)
                    }
                }
            }
        }
    }

    if (showAddEditTenant) {
        AddEditTenantDialog(
            existingTenant = editingTenant,
            defaultRent = settings.defaultMonthlyRent,
            defaultEntryFee = settings.defaultEntryFee,
            onDismiss = { showAddEditTenant = false },
            onSave = { name, email, father, mother, phone, pPhone, addr, city, inst, aadhaar, emerg, room, bed, join, rent, entry, entryPaid, dueDay, status ->
                viewModel.saveTenant(
                    existingTenant = editingTenant,
                    studentName = name,
                    studentEmail = email,
                    fatherName = father,
                    motherName = mother,
                    phone = phone,
                    parentPhone = pPhone,
                    permanentAddress = addr,
                    homeCityState = city,
                    instituteOrCompany = inst,
                    rawAadhaar = aadhaar,
                    emergencyContact = emerg,
                    roomNumber = room,
                    bedLabel = bed,
                    joiningDate = join,
                    monthlyRent = rent,
                    entryFee = entry,
                    entryFeePaid = entryPaid,
                    dueDayOfMonth = dueDay,
                    residenceStatus = status
                )
                showAddEditTenant = false
            }
        )
    }

    kycDetailTenant?.let { tenant ->
        TenantKycDetailDialog(
            tenant = tenant,
            onDismiss = { kycDetailTenant = null },
            onEdit = {
                kycDetailTenant = null
                editingTenant = tenant
                showAddEditTenant = true
            }
        )
    }

    paymentTarget?.let { (tenant, feeType) ->
        RecordPaymentDialog(
            tenant = tenant,
            defaultBillingMonth = viewModel.currentBillingMonth,
            initialFeeType = feeType,
            onDismiss = { paymentTarget = null },
            onSubmit = { type, month, due, paid, method, ref, notes ->
                viewModel.recordFeePayment(
                    existingRecordId = null,
                    tenant = tenant,
                    feeType = type,
                    billingMonth = month,
                    amountDue = due,
                    amountPaid = paid,
                    paymentMethod = method,
                    transactionRef = ref,
                    notes = notes
                )
                paymentTarget = null
            }
        )
    }

    if (showNotificationDialog) {
        AdminNotificationCenterDialog(
            allTenants = allTenants,
            preselectedTenant = notificationPreselectTenant,
            onDismiss = { showNotificationDialog = false },
            onSend = { title, message, type, selected ->
                viewModel.sendNotification(title, message, type, selected)
                showNotificationDialog = false
            }
        )
    }
}
