package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ThemeMode
import com.example.ui.components.ModelSelectorBottomSheet
import com.example.ui.components.ModelSelectorChip
import com.example.ui.components.NewProjectDialog
import com.example.ui.components.OpenCodeStatusPill
import com.example.ui.components.WorkspaceSidebar
import com.example.ui.screens.ApiSettingsScreen
import com.example.ui.screens.ChatWorkspaceScreen
import com.example.ui.screens.ModelManagerScreen
import com.example.ui.screens.ProjectContextScreen
import com.example.ui.ConnectionState
import com.example.ui.OpenCodeViewModel
import com.example.ui.WorkspaceTab
import com.example.ui.theme.OpenCodeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: OpenCodeViewModel = viewModel()
      val settings by viewModel.settings.collectAsStateWithLifecycle()

      OpenCodeTheme(themeMode = settings.themeMode) {
        OpenCodeCompanionApp(viewModel = viewModel)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenCodeCompanionApp(viewModel: OpenCodeViewModel) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val drawerState = rememberDrawerState(DrawerValue.Closed)

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val projects by viewModel.projects.collectAsStateWithLifecycle()
  val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
  val conversations by viewModel.activeProjectConversations.collectAsStateWithLifecycle()
  val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
  val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
  val projectFiles by viewModel.activeProjectFiles.collectAsStateWithLifecycle()
  val models by viewModel.models.collectAsStateWithLifecycle()
  val activeModel by viewModel.activeModel.collectAsStateWithLifecycle()
  val apiKeys by viewModel.apiKeys.collectAsStateWithLifecycle()
  val openCodeStatus by viewModel.openCodeStatus.collectAsStateWithLifecycle()
  val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
  val isSending by viewModel.isSending.collectAsStateWithLifecycle()
  val isDiscovering by viewModel.isDiscovering.collectAsStateWithLifecycle()
  val testingKeyId by viewModel.testingKeyId.collectAsStateWithLifecycle()
  val switchBanner by viewModel.latestSwitchBanner.collectAsStateWithLifecycle()

  var showModelSheet by remember { mutableStateOf(false) }
  var showNewProjectDialog by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }

  // Zero-permission Android Storage Access Framework launchers
  val folderPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        viewModel.openLocalProjectFolder(uri)
      }
    }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        }
        viewModel.attachFileFromUri(uri)
      }
    }

  LaunchedEffect(Unit) {
    viewModel.snackbarEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideLayout = maxWidth >= 720.dp

    val sidebarContent: @Composable () -> Unit = {
      WorkspaceSidebar(
        projects = projects,
        activeProject = activeProject,
        conversations = conversations,
        activeConversation = activeConversation,
        activeTab = activeTab,
        openCodeStatus = openCodeStatus,
        onSelectProject = { proj ->
          viewModel.selectProject(proj)
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onDeleteProject = { viewModel.deleteProject(it) },
        onNewProjectClick = {
          showNewProjectDialog = true
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onOpenFolderClick = {
          folderPickerLauncher.launch(null)
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onSelectConversation = { conv ->
          viewModel.selectConversation(conv)
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onDeleteConversation = { viewModel.deleteConversation(it) },
        onNewConversationClick = {
          viewModel.createNewConversation()
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onNavigateTab = { tab ->
          viewModel.navigateTo(tab)
          if (!isWideLayout) scope.launch { drawerState.close() }
        },
        onSyncOpenCode = { viewModel.syncFromOpenCodeServer() },
      )
    }

    val mainWorkbench: @Composable () -> Unit = {
      Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
              ),
            navigationIcon = {
              if (!isWideLayout) {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.testTag("open_sidebar_btn"),
                ) {
                  Icon(Icons.Filled.Menu, contentDescription = "Open sidebar")
                }
              }
            },
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                ModelSelectorChip(
                  activeModel = activeModel,
                  onClick = { showModelSheet = true },
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (isWideLayout) {
                  OpenCodeStatusPill(
                    status = openCodeStatus,
                    onClick = { viewModel.performHealthCheck(silent = false) },
                  )
                }
              }
            },
            actions = {
              if (!isWideLayout) {
                OpenCodeStatusPill(
                  status = openCodeStatus,
                  onClick = { viewModel.performHealthCheck(silent = false) },
                  modifier = Modifier.padding(end = 4.dp),
                )
              }
              IconButton(
                onClick = { viewModel.cycleThemeMode() },
                modifier = Modifier.testTag("toggle_theme_btn"),
              ) {
                Icon(
                  imageVector =
                    if (settings.themeMode == ThemeMode.LIGHT) Icons.Filled.DarkMode
                    else Icons.Filled.LightMode,
                  contentDescription = "Switch theme",
                )
              }
              IconButton(
                onClick = { showAboutDialog = true },
                modifier = Modifier.testTag("about_app_btn"),
              ) {
                Icon(Icons.Filled.Info, contentDescription = "About this app")
              }
              IconButton(
                onClick = { viewModel.navigateTo(WorkspaceTab.API_SETTINGS) },
                modifier = Modifier.testTag("topbar_api_settings_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Settings,
                  contentDescription = "API & OpenCode Settings",
                )
              }
            },
          )
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          AnimatedContent(targetState = activeTab, label = "workspaceTabTransition") { tab ->
            when (tab) {
              WorkspaceTab.CHAT ->
                ChatWorkspaceScreen(
                  activeProject = activeProject,
                  activeConversation = activeConversation,
                  messages = messages,
                  projectFiles = projectFiles,
                  activeModel = activeModel,
                  hasConfiguredKeys = apiKeys.any { it.isEnabled },
                  openCodeOnline = openCodeStatus.state == ConnectionState.CONNECTED,
                  isSending = isSending,
                  switchBanner = switchBanner,
                  onDismissSwitchBanner = { viewModel.dismissSwitchBanner() },
                  onSendMessage = { viewModel.sendMessage(it) },
                  onAttachCodeFile = {
                    if (activeProject == null) {
                      showNewProjectDialog = true
                    } else {
                      filePickerLauncher.launch(arrayOf("*/*"))
                    }
                  },
                  onOpenProjectMemory = { viewModel.navigateTo(WorkspaceTab.PROJECT_MEMORY) },
                  onOpenApiSettings = { viewModel.navigateTo(WorkspaceTab.API_SETTINGS) },
                  onCreateProject = { showNewProjectDialog = true },
                )

              WorkspaceTab.MODELS ->
                ModelManagerScreen(
                  models = models,
                  preferFreeTier = settings.preferFreeTier,
                  autoSwitchOnQuota = settings.autoSwitchOnQuota,
                  isDiscovering = isDiscovering,
                  onSetPreferFreeTier = { viewModel.setPreferFreeTier(it) },
                  onSetAutoSwitchOnQuota = { viewModel.setAutoSwitchOnQuota(it) },
                  onDiscoverModels = { viewModel.discoverModelsFromAllKeys() },
                  onToggleModelEnabled = { m, enabled -> viewModel.toggleModelEnabled(m, enabled) },
                  onSetDefaultModel = { viewModel.setDefaultModel(it) },
                  onMovePriority = { m, up -> viewModel.moveModelPriority(m, up) },
                  onClearCooldown = { viewModel.clearModelCooldown(it) },
                  onBack = { viewModel.navigateTo(WorkspaceTab.CHAT) },
                )

              WorkspaceTab.API_SETTINGS ->
                ApiSettingsScreen(
                  settings = settings,
                  openCodeStatus = openCodeStatus,
                  apiKeys = apiKeys,
                  testingKeyId = testingKeyId,
                  maskKey = { viewModel.maskKey(it) },
                  decryptKey = { viewModel.decryptKey(it) },
                  onSaveOpenCodeConfig = { url, user, pass, auto ->
                    viewModel.saveOpenCodeServerConfig(url, user, pass, auto)
                  },
                  onSyncOpenCode = { viewModel.syncFromOpenCodeServer() },
                  onAddApiKey = { prov, lbl, raw, base, sync ->
                    viewModel.addApiKey(prov, lbl, raw, base, sync)
                  },
                  onToggleKeyEnabled = { key, enabled -> viewModel.toggleApiKeyEnabled(key, enabled) },
                  onTestApiKey = { viewModel.testApiKey(it) },
                  onDeleteApiKey = { viewModel.deleteApiKey(it) },
                  onSetThemeMode = { viewModel.setThemeMode(it) },
                  onBack = { viewModel.navigateTo(WorkspaceTab.CHAT) },
                )

              WorkspaceTab.PROJECT_MEMORY ->
                ProjectContextScreen(
                  project = activeProject,
                  conversation = activeConversation,
                  files = projectFiles,
                  onSaveMemory = { proj, name, path, stack, instr, mem, task ->
                    viewModel.updateProjectMemory(proj, name, path, stack, instr, mem, task)
                  },
                  onSaveTaskNote = { viewModel.updateUnfinishedTaskNote(it) },
                  onAttachFile = { filePickerLauncher.launch(arrayOf("*/*")) },
                  onRemoveFile = { viewModel.removeProjectFile(it) },
                  onCreateProject = { showNewProjectDialog = true },
                  onBack = { viewModel.navigateTo(WorkspaceTab.CHAT) },
                )
            }
          }
        }
      }
    }

    if (isWideLayout) {
      Row(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.width(290.dp).fillMaxHeight()) {
          sidebarContent()
        }
        VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          mainWorkbench()
        }
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
            sidebarContent()
          }
        },
        content = mainWorkbench,
      )
    }
  }

  if (showModelSheet) {
    ModelSelectorBottomSheet(
      models = models,
      activeModel = activeModel,
      onSelectModel = { viewModel.selectModelForActiveConversation(it) },
      onManageModels = { viewModel.navigateTo(WorkspaceTab.MODELS) },
      onDismiss = { showModelSheet = false },
    )
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      title = { Text("About OpenCode AI Orchestrator") },
      text = {
        androidx.compose.foundation.layout.Column {
          Text("An independent AI workspace built around your projects and connected AI providers.")
          Text("Created and maintained by Samrat")
          Text("@samrat-smju", color = MaterialTheme.colorScheme.primary)
          Text("GitHub: github.com/samrat-smju", color = MaterialTheme.colorScheme.primary)
        }
      },
      confirmButton = {
        TextButton(onClick = {
          showAboutDialog = false
          runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/samrat-smju")))
          }
        }) { Text("View GitHub profile") }
      },
      dismissButton = { TextButton(onClick = { showAboutDialog = false }) { Text("Close") } },
    )
  }

  if (showNewProjectDialog) {
    NewProjectDialog(
      onDismiss = { showNewProjectDialog = false },
      onCreate = { name, path, stack, instructions, memory ->
        viewModel.createProject(name, path, stack, instructions, memory)
      },
    )
  }
}
