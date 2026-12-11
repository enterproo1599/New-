package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.AssetKind
import com.example.domain.model.ChainageEngine
import com.example.domain.security.Permissions
import com.example.ui.theme.SiteProgressThemeTokens
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VectorLetterALogo
import com.example.ui.viewmodel.MainUiState
import com.example.ui.viewmodel.MainViewModel
import java.util.Locale

enum class AppTab(val label: String, val icon: ImageVector, val testTag: String) {
    DASHBOARD("رئيسية", Icons.Rounded.Dashboard, "tab_dashboard"),
    MAP("خريطة", Icons.Rounded.Map, "tab_map"),
    SECTIONS("قطاعات", Icons.Rounded.Layers, "tab_sections"),
    REQUESTS("فحص", Icons.Rounded.AssignmentTurnedIn, "tab_requests"),
    CHAT("دردشة", Icons.AutoMirrored.Rounded.Chat, "tab_chat"),
    AI("AI", Icons.Rounded.AutoAwesome, "tab_ai"),
    SETTINGS("مزيد", Icons.Rounded.Settings, "tab_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppShell(
    viewModel: MainViewModel,
    onSignOutOrSwitchAccount: () -> Unit,
    onRequestGoogleLink: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    val systemIsDark = isSystemInDarkTheme()
    val canImportFiles = Permissions.canImportFiles(state.currentRole, viewModel.actorEmail)
    val canManageProjects = Permissions.canManageProjects(state.currentRole, viewModel.actorEmail)
    val canAccessChat = Permissions.canAccessConsultantChat(state.currentRole, viewModel.actorEmail)
    val allowAiProposals = Permissions.canUseAiActionProposals(state.currentRole, viewModel.actorEmail)
    val visibleTabs = remember(canAccessChat) {
        AppTab.entries.filter { tab -> tab != AppTab.CHAT || canAccessChat }
    }
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var isMapFullscreen by rememberSaveable { mutableStateOf(false) }
    var showProjectSwitcher by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showAiSheet by remember { mutableStateOf(false) }
    var showConsultantChat by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(visibleTabs, selectedTab) {
        if (selectedTab !in visibleTabs) {
            selectedTab = visibleTabs.firstOrNull() ?: AppTab.DASHBOARD
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectSharedContent(context, uri, null)
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isMapFullscreen || selectedTab != AppTab.MAP) {
                Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = brand.topBarContainer,
                        titleContentColor = brand.onTopBarContainer
                    ),
                    navigationIcon = {
                        Box(modifier = Modifier.padding(start = 10.dp)) {
                            VectorLetterALogo(size = 38.dp, animated = false)
                        }
                    },
                    title = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showProjectSwitcher = true }
                                .padding(end = 4.dp)
                                .testTag("project_switcher_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = state.activeProject?.name ?: state.settings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = brand.onTopBarContainer,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    Icons.Rounded.SwapHoriz,
                                    contentDescription = "تبديل المشروع",
                                    tint = brand.warmAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            SyncStatusPill(state = state)
                        }

                        DropdownMenu(
                            expanded = showProjectSwitcher,
                            onDismissRequest = { showProjectSwitcher = false }
                        ) {
                            state.projects.forEach { proj ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${proj.name} (${ChainageEngine.formatDigits((proj.totalTargetLengthM / 1000.0).let { "%.1f".format(Locale.US, it) }, state.settings.digitPreference)} كم)",
                                            fontWeight = if (proj.id == state.activeProject?.id) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        viewModel.selectProject(proj.id)
                                        showProjectSwitcher = false
                                    }
                                )
                            }
                            if (canManageProjects) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    text = { Text("إنشاء مشروع جديد", fontWeight = FontWeight.Bold) },
                                    onClick = {
                                        showProjectSwitcher = false
                                        showNewProjectDialog = true
                                    }
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val next = if (state.settings.themeMode == ThemeMode.HIGH_CONTRAST) {
                                    ThemeMode.SYSTEM
                                } else {
                                    ThemeMode.HIGH_CONTRAST
                                }
                                viewModel.setThemeMode(next)
                            },
                            modifier = Modifier.testTag("top_high_contrast_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (brand.isHighContrast) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                                border = if (brand.isHighContrast) BorderStroke(1.8.dp, scheme.outline) else null,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Contrast,
                                        contentDescription = "تباين عالٍ تحت الشمس",
                                        tint = if (brand.isHighContrast) scheme.onPrimaryContainer else brand.onTopBarContainer
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = when (state.settings.themeMode) {
                                    ThemeMode.SYSTEM -> if (systemIsDark) ThemeMode.HIGH_CONTRAST else ThemeMode.DARK
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.HIGH_CONTRAST
                                    ThemeMode.HIGH_CONTRAST -> ThemeMode.LIGHT
                                }
                                viewModel.setThemeMode(next)
                            },
                            modifier = Modifier.testTag("top_theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (brand.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "تبديل المظهر فاتح / داكن / تباين عالٍ",
                                tint = brand.onTopBarContainer
                            )
                        }
                        if (canImportFiles) {
                            IconButton(
                                onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.testTag("top_import_file_button")
                            ) {
                                Icon(Icons.Rounded.FolderOpen, contentDescription = "استيراد ملف", tint = brand.onTopBarContainer)
                            }
                        }
                        if (canManageProjects) {
                            IconButton(
                                onClick = { showNewProjectDialog = true },
                                modifier = Modifier.testTag("top_new_project_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "مشروع جديد", tint = brand.gold)
                            }
                        }
                    }
                )
                if (brand.isHighContrast) {
                    HorizontalDivider(thickness = 2.dp, color = scheme.outline)
                }
                }
                }
            },
            floatingActionButton = {
                if (state.modules.aiEnabled &&
                    selectedTab != AppTab.AI &&
                    selectedTab != AppTab.CHAT &&
                    (!isMapFullscreen || selectedTab != AppTab.MAP)
                ) {
                    FloatingActionButton(
                        onClick = { selectedTab = AppTab.AI },
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                        shape = CircleShape,
                        modifier = Modifier.testTag("ai_assistant_fab")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "المساعد الذكي")
                    }
                }
            },
            bottomBar = {
                if (!isExpanded && (!isMapFullscreen || selectedTab != AppTab.MAP)) {
                    Column {
                        HorizontalDivider(
                            thickness = if (brand.isHighContrast) 2.dp else 1.dp,
                            color = scheme.outline.copy(alpha = if (brand.isHighContrast) 1f else 0.35f)
                        )
                        Surface(
                            color = scheme.surface,
                            tonalElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                visibleTabs.forEach { tab ->
                                    val selected = selectedTab == tab
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedTab = tab }
                                            .padding(vertical = 5.dp)
                                            .testTag(tab.testTag),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    color = if (selected) {
                                                        if (brand.isHighContrast) scheme.primaryContainer else scheme.secondaryContainer
                                                    } else {
                                                        androidx.compose.ui.graphics.Color.Transparent
                                                    },
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = tab.label,
                                                tint = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Text(
                                            text = tab.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded && (!isMapFullscreen || selectedTab != AppTab.MAP)) {
                    NavigationRail(
                        containerColor = scheme.surface,
                        contentColor = scheme.onSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        visibleTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        AppTab.DASHBOARD -> DashboardTab(
                            state = state,
                            actorEmail = viewModel.actorEmail,
                            onCreateProject = { showNewProjectDialog = true },
                            onImportFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                            onOpenAi = { selectedTab = AppTab.AI },
                            onGoToSections = { selectedTab = AppTab.SECTIONS },
                            onGoToMap = { selectedTab = AppTab.MAP }
                        )
                        AppTab.MAP -> MapTab(
                            state = state,
                            viewModel = viewModel,
                            isFullscreen = isMapFullscreen,
                            onToggleFullscreen = { isMapFullscreen = it },
                            onNavigateToSections = {
                                isMapFullscreen = false
                                selectedTab = AppTab.SECTIONS
                            },
                            onCreateProject = { showNewProjectDialog = true }
                        )
                        AppTab.SECTIONS -> AssetsAndSectionsTab(
                            state = state,
                            viewModel = viewModel,
                            onOpenFilePicker = { filePickerLauncher.launch(arrayOf("*/*")) },
                            onCreateProject = { showNewProjectDialog = true }
                        )
                        AppTab.REQUESTS -> RequestsAndCameraTab(
                            state = state,
                            viewModel = viewModel,
                            onCreateProject = { showNewProjectDialog = true }
                        )
                        AppTab.CHAT -> {
                            if (canAccessChat) {
                                ConsultantChatScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    onCreateProject = { showNewProjectDialog = true }
                                )
                            } else {
                                DashboardTab(
                                    state = state,
                                    actorEmail = viewModel.actorEmail,
                                    onCreateProject = { showNewProjectDialog = true },
                                    onImportFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                                    onOpenAi = { selectedTab = AppTab.AI },
                                    onGoToSections = { selectedTab = AppTab.SECTIONS },
                                    onGoToMap = { selectedTab = AppTab.MAP }
                                )
                            }
                        }
                        AppTab.AI -> AiAssistantTab(
                            state = state,
                            viewModel = viewModel
                        )
                        AppTab.SETTINGS -> MoreTab(
                            state = state,
                            viewModel = viewModel,
                            onNavigateToChat = { if (canAccessChat) selectedTab = AppTab.CHAT },
                            onOpenAi = { selectedTab = AppTab.AI },
                            onSignOut = onSignOutOrSwitchAccount,
                            onLinkGoogle = onRequestGoogleLink
                        )
                    }
                }
            }
        }
    }

    if (showConsultantChat && canAccessChat) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showConsultantChat = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopAppBar(
                        title = { Text("محادثة الاستشاريين والفريق الهندسي") },
                        navigationIcon = {
                            TextButton(onClick = { showConsultantChat = false }) {
                                Text("إغلاق / رجوع")
                            }
                        }
                    )
                    ConsultantChatScreen(
                        state = state,
                        viewModel = viewModel,
                        onCreateProject = { showNewProjectDialog = true }
                    )
                }
            }
        }
    }

    if (showNewProjectDialog && canManageProjects) {
        NewProjectWizardDialog(
            canImportFiles = canImportFiles,
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, kind, crs, lenKm ->
                viewModel.createProject(name, kind, crs, lenKm)
                showNewProjectDialog = false
            },
            onCreateFromFile = {
                showNewProjectDialog = false
                filePickerLauncher.launch(arrayOf("*/*"))
            }
        )
    }

    state.pendingImportPreview?.let { preview ->
        SmartImportPreviewDialog(
            preview = preview,
            hasActiveProject = state.activeProject != null,
            onDismiss = { viewModel.dismissImportPreview() },
            onConfirm = { newName ->
                viewModel.commitImportPreview(context, newName)
            }
        )
    }

    if (showAiSheet) {
        AiAssistantModalSheet(
            state = state,
            allowProposals = allowAiProposals,
            onDismiss = { showAiSheet = false },
            onSendPrompt = { viewModel.askAi(it) },
            onApplyProposal = { viewModel.applyAiProposal(it) },
            onDismissProposal = { viewModel.dismissAiProposal() }
        )
    }
}

@Composable
private fun SyncStatusPill(state: MainUiState) {
    val s = state.syncStatus
    val brand = SiteProgressThemeTokens.colors
    val syncTone = if (brand.isHighContrast) brand.onTopBarContainer else brand.onTopBarContainer.copy(alpha = 0.85f)
    val (color, icon, txt) = when {
        !s.isCloudLinked -> Triple(brand.warmAmber, Icons.Rounded.CloudOff, "عمل محلي (اربط Google للمزامنة)")
        s.isSyncing -> Triple(brand.syncAmber, Icons.Rounded.CloudSync, "جاري المزامنة تلقائياً...")
        s.blockedOps > 0 -> Triple(MaterialTheme.colorScheme.error, Icons.Rounded.CloudOff, "خطأ صلاحيات (${s.blockedOps})")
        !s.isOnline -> Triple(brand.syncAmber, Icons.Rounded.CloudOff, "أوفلاين • محفوظ محلياً (${s.pendingOps})")
        s.pendingOps > 0 -> Triple(brand.syncAmber, Icons.Rounded.CloudSync, "معلق للمزامنة (${s.pendingOps})")
        else -> Triple(brand.syncGreen, Icons.Rounded.CloudDone, "مزامن مع السحابة والموقع")
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Text(text = txt, style = MaterialTheme.typography.bodyMedium, color = syncTone, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun NewProjectWizardDialog(
    canImportFiles: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String, AssetKind, String, Double) -> Unit,
    onCreateFromFile: () -> Unit
) {
    val brand = SiteProgressThemeTokens.colors
    val scheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var selectedKind by remember { mutableStateOf(AssetKind.ROAD) }
    var crsEpsg by remember { mutableStateOf("EPSG:32636") }
    var lengthKm by remember { mutableStateOf("10.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنشاء مشروع جديد", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (canImportFiles) {
                    OutlinedButton(
                        onClick = onCreateFromFile,
                        border = BorderStroke(1.dp, brand.gold),
                        modifier = Modifier.fillMaxWidth().testTag("wizard_import_file_button")
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("استيراد وتعرف تلقائي من ملف KMZ / DXF / واتساب")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المشروع (مثال: مدقات غرب المنيا)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_project_name_input")
                )

                Text("نوع الأصول:", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    AssetKind.entries.forEach { kind ->
                        val active = selectedKind == kind
                        OutlinedButton(
                            onClick = { selectedKind = kind },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) scheme.primaryContainer else scheme.surface,
                                contentColor = if (active) scheme.onPrimaryContainer else scheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(kind.arabicLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                OutlinedTextField(
                    value = crsEpsg,
                    onValueChange = { crsEpsg = it },
                    label = { Text("نظام الإحداثيات CRS (افتراضي EPSG:32636)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lengthKm,
                    onValueChange = { lengthKm = it },
                    label = { Text("الطول المستهدف (كم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name, selectedKind, crsEpsg, lengthKm.toDoubleOrNull() ?: 0.0)
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_project_button")
            ) {
                Text("إنشاء ومزامنة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun SmartImportPreviewDialog(
    preview: com.example.domain.parser.SmartImportResult,
    hasActiveProject: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var projectName by remember { mutableStateOf(preview.suggestedProjectName.ifBlank { "مشروع جديد" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("نتائج التعرف الذكي (${preview.detectedType.arabicLabel})", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (!hasActiveProject) {
                    OutlinedTextField(
                        value = projectName,
                        onValueChange = { projectName = it },
                        label = { Text("اسم المشروع الجديد") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("• الطرق / الأصول المكتشفة: ${preview.assets.size}")
                Text("• الشركات المقاولة: ${preview.companies.joinToString("، ").ifBlank { "—" }}")
                Text("• القطاعات المستلمة المستخرجة: ${preview.sections.size}")
                Text("• طلبات الفحص: ${preview.requests.size}")
                Text("• نقاط المساحة: ${preview.surveyPoints.size}")
                if (preview.overlays.isNotEmpty()) {
                    Text("• طبقات الخريطة (KMZ/KML): ${preview.overlays.size}")
                }
                preview.warnings.forEach { w ->
                    Text("⚠️ $w", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(if (hasActiveProject) null else projectName) },
                modifier = Modifier.testTag("confirm_smart_import_button")
            ) {
                Text("اعتماد ومزامنة الكل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiAssistantModalSheet(
    state: MainUiState,
    allowProposals: Boolean,
    onDismiss: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onApplyProposal: (com.example.domain.model.AiActionProposal) -> Unit,
    onDismissProposal: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val brand = SiteProgressThemeTokens.colors
    var input by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = brand.gold)
                Column {
                    Text("المساعد الهندسي الذكي", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (!allowProposals) "استفسار وقراءة فقط لبيانات شركتك"
                        else if (state.settings.useCustomApiKey) "يعمل بمفتاح Gemini API المخصص"
                        else "يعمل بالذكاء السحابي المدمج (Gemini AI Logic)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { input = if (allowProposals) "لخص لي نسب التنفيذ وأعلى شركة حالياً" else "لخص لي موقف تنفيذ شركتي الحالي" },
                    modifier = Modifier.weight(1f)
                ) { Text("ملخص التنفيذ", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                if (allowProposals) {
                    OutlinedButton(
                        onClick = { input = "ضيف قطاع فرمة على SR10 من 0+500 لـ 1+200 لشركة الخليج" },
                        modifier = Modifier.weight(1f)
                    ) { Text("أمر إضافة قطاع", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.aiMessages.isEmpty()) {
                    Text(
                        if (allowProposals) "اسألني عن أي طريق أو شركة أو طلب، أو اطلب مني مباشرة إضافة قطاع جديد بالمشروع!"
                        else "اسألني عن موقف تنفيذ وطلبات شركتك فقط — غير متاح إضافة أو تعديل بيانات.",
                        color = scheme.onSurfaceVariant
                    )
                }
                state.aiMessages.forEach { (sender, msg) ->
                    val isUser = sender == "أنت"
                    Surface(
                        color = if (isUser) scheme.primaryContainer else scheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                sender,
                                fontWeight = FontWeight.Bold,
                                color = if (isUser) scheme.onPrimaryContainer else scheme.primary
                            )
                            Text(
                                msg,
                                color = if (isUser) scheme.onPrimaryContainer else scheme.onSurface
                            )
                        }
                    }
                }
                if (state.aiLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                        Text("جاري تحليل بيانات المشروع...")
                    }
                }
                state.aiError?.let { err ->
                    Text("❌ $err", color = scheme.error)
                }
            }

            if (allowProposals) {
                state.aiProposal?.let { prop ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = brand.gravel2Emerald.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, brand.gravel2Emerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("إجراء مقترح جاهز للتنفيذ (${prop.actionType})", fontWeight = FontWeight.Bold, color = brand.gravel2Emerald)
                            Text("الطريق: ${prop.assetCode} | الشركة: ${prop.companyName} | البند: ${prop.workItemKey}")
                            Text("المحطات: ${ChainageEngine.formatMetersToChainage(prop.fromM.toLong())} → ${ChainageEngine.formatMetersToChainage(prop.toM.toLong())}")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApplyProposal(prop) },
                                    modifier = Modifier.testTag("apply_ai_proposal_button")
                                ) {
                                    Text("تنفيذ وحفظ تلقائي")
                                }
                                TextButton(onClick = onDismissProposal) { Text("تجاهل") }
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("اكتب سؤالك أو طلبك هنا...") },
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        val txt = input.trim()
                        if (txt.isNotBlank()) {
                            onSendPrompt(txt)
                            input = ""
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "إرسال", tint = brand.gold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
