package com.example.skilltreestcl.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Approval
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.skilltreestcl.model.NavSection
import com.example.skilltreestcl.ui.components.BiometricLockOverlay
import com.example.skilltreestcl.ui.components.Enterprise360Dialog
import com.example.skilltreestcl.ui.components.QuickAddSheet
import com.example.skilltreestcl.ui.theme.EmeraldPrimary
import com.example.skilltreestcl.viewmodel.StclViewModel
import com.example.skilltreestcl.viewmodel.SyncStatus
import kotlinx.coroutines.launch

private fun navIcon(section: NavSection): ImageVector = when (section) {
    NavSection.DASHBOARD -> Icons.Outlined.Dashboard
    NavSection.RFP_PLANNER -> Icons.Outlined.AutoAwesome
    NavSection.TENDERS -> Icons.Outlined.Gavel
    NavSection.EMD -> Icons.Outlined.AccountBalance
    NavSection.PBG -> Icons.Outlined.Shield
    NavSection.PROJECTS -> Icons.Outlined.AssignmentTurnedIn
    NavSection.FINANCE -> Icons.Outlined.AccountBalanceWallet
    NavSection.DOCUMENTS -> Icons.Outlined.Description
    NavSection.REPORTS -> Icons.Outlined.Assessment
    NavSection.GOALS -> Icons.Outlined.Flag
    NavSection.NOTIFICATIONS -> Icons.Outlined.Notifications
    NavSection.APPROVALS -> Icons.Outlined.Approval
    NavSection.USERS -> Icons.Outlined.AdminPanelSettings
    NavSection.INTEGRATIONS -> Icons.Outlined.Hub
    NavSection.AUDIT -> Icons.Outlined.History
    NavSection.SETTINGS -> Icons.Outlined.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: StclViewModel,
    onSignOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var searchExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.toast?.id) {
        val toast = uiState.toast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(toast.text)
        viewModel.dismissToast()
    }

    if (uiState.biometricLocked) {
        BiometricLockOverlay(onUnlocked = { viewModel.setBiometricLocked(false) })
        return
    }

    if (uiState.activeSection != NavSection.DASHBOARD) {
        BackHandler {
            viewModel.navigateTo(NavSection.DASHBOARD)
        }
    }

    val visibleSections = uiState.visibleSections
    val bottomSections = remember(visibleSections) {
        listOf(
            NavSection.DASHBOARD,
            NavSection.TENDERS,
            NavSection.EMD,
            NavSection.PROJECTS,
            NavSection.FINANCE,
        ).filter { it in visibleSections }.ifEmpty { visibleSections.take(5) }
    }

    val syncLabel = when (val s = uiState.syncStatus) {
        SyncStatus.Idle -> ""
        SyncStatus.Syncing -> "Syncing…"
        is SyncStatus.Synced -> s.label
        is SyncStatus.Offline -> s.message
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(292.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Text(
                            text = "Skill Tree STCL",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldPrimary,
                        )
                        Text(
                            text = "${viewModel.actorName} · ${uiState.activeRole}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (syncLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(syncLabel, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    visibleSections.forEach { sec ->
                        NavigationDrawerItem(
                            icon = { Icon(navIcon(sec), contentDescription = sec.label) },
                            label = { Text(sec.label) },
                            selected = uiState.activeSection == sec,
                            onClick = {
                                viewModel.navigateTo(sec)
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_${sec.route}"),
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    NavigationDrawerItem(
                        icon = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Sign Out") },
                        label = { Text("Sign Out") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_sign_out"),
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().padding(top = 8.dp),
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        bottomSections.forEach { sec ->
                            NavigationRailItem(
                                selected = uiState.activeSection == sec,
                                onClick = { viewModel.navigateTo(sec) },
                                icon = { Icon(navIcon(sec), contentDescription = sec.label) },
                                label = { Text(sec.label.substringBefore(' ')) },
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("nav_menu_button"),
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open navigation menu")
                                }
                            },
                            title = {
                                if (searchExpanded) {
                                    OutlinedTextField(
                                        value = uiState.globalSearch,
                                        onValueChange = { viewModel.setGlobalSearch(it) },
                                        placeholder = { Text("Search tenders, clients…") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("global_search_input"),
                                    )
                                } else {
                                    Column {
                                        Text(
                                            text = uiState.activeSection.label,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = syncLabel.ifBlank { uiState.activeRole },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { searchExpanded = !searchExpanded },
                                    modifier = Modifier.testTag("toggle_search_button"),
                                ) {
                                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                                }
                                IconButton(
                                    onClick = { viewModel.toggleDarkMode() },
                                    modifier = Modifier.testTag("toggle_theme_button"),
                                ) {
                                    Icon(
                                        if (uiState.appState.settings.darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = "Toggle theme",
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.setBiometricLocked(true) },
                                    modifier = Modifier.testTag("lock_app_button"),
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = "Lock workspace")
                                }
                            },
                        )
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = { viewModel.setShowQuickAdd(true) },
                            containerColor = EmeraldPrimary,
                            modifier = Modifier.testTag("quick_add_fab"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Quick Add")
                        }
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            NavigationBar(
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            ) {
                                bottomSections.forEach { sec ->
                                    NavigationBarItem(
                                        selected = uiState.activeSection == sec,
                                        onClick = { viewModel.navigateTo(sec) },
                                        icon = { Icon(navIcon(sec), contentDescription = sec.label) },
                                        label = {
                                            Text(
                                                text = sec.label.substringBefore(' '),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.testTag("bottom_nav_${sec.route}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        when (uiState.activeSection) {
                            NavSection.DASHBOARD -> DashboardScreen(uiState, viewModel)
                            NavSection.RFP_PLANNER -> RfpPlannerScreen(uiState, viewModel)
                            NavSection.TENDERS -> TendersScreen(uiState, viewModel)
                            NavSection.EMD -> EmdPbgScreen(initialTab = 0, uiState = uiState, viewModel = viewModel)
                            NavSection.PBG -> EmdPbgScreen(initialTab = 1, uiState = uiState, viewModel = viewModel)
                            NavSection.PROJECTS -> ProjectsScreen(uiState, viewModel)
                            NavSection.FINANCE -> FinanceScreen(uiState, viewModel)
                            NavSection.DOCUMENTS -> DocumentsScreen(uiState, viewModel)
                            NavSection.REPORTS -> ReportsScreen(uiState, viewModel)
                            NavSection.GOALS -> GoalsScreen(uiState, viewModel)
                            NavSection.NOTIFICATIONS -> NotificationsScreen(uiState, viewModel)
                            NavSection.APPROVALS -> ApprovalsScreen(uiState, viewModel)
                            NavSection.USERS -> UsersRolesScreen(uiState, viewModel)
                            NavSection.INTEGRATIONS -> IntegrationsScreen(uiState)
                            NavSection.AUDIT -> AuditLogsScreen(uiState)
                            NavSection.SETTINGS -> SettingsScreen(uiState, viewModel)
                        }
                    }
                }
            }
        }
    }

    if (uiState.showQuickAdd) {
        QuickAddSheet(
            viewModel = viewModel,
            aiBusy = uiState.aiBusy,
            aiStatusLabel = uiState.aiStatusLabel,
            existingTenderCount = uiState.appState.tenders.size,
            onDismiss = { viewModel.setShowQuickAdd(false) },
        )
    }

    if (uiState.showEnterprise360) {
        Enterprise360Dialog(
            analytics = uiState.analytics,
            onDismiss = { viewModel.setShowEnterprise360(false) },
        )
    }
}
