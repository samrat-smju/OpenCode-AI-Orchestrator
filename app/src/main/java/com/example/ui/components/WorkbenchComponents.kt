package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AiModelEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProviderType
import com.example.ui.ConnectionState
import com.example.ui.OpenCodeStatus
import com.example.ui.WorkspaceTab
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun OpenCodeStatusPill(
  status: OpenCodeStatus,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val dotColor by
    animateColorAsState(
      targetValue =
        when (status.state) {
          ConnectionState.CONNECTED -> MaterialTheme.colorScheme.secondary
          ConnectionState.CHECKING -> MaterialTheme.colorScheme.tertiary
          ConnectionState.OFFLINE -> MaterialTheme.colorScheme.error
        },
      label = "statusDot",
    )
  val containerColor =
    when (status.state) {
      ConnectionState.CONNECTED -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
      ConnectionState.CHECKING -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
      ConnectionState.OFFLINE -> MaterialTheme.colorScheme.surfaceVariant
    }
  val label =
    when (status.state) {
      ConnectionState.CONNECTED ->
        if (!status.version.isNullOrBlank()) "OpenCode v${status.version}" else "OpenCode Online"
      ConnectionState.CHECKING -> "Checking..."
      ConnectionState.OFFLINE -> "Direct / Offline"
    }

  Surface(
    onClick = onClick,
    modifier = modifier.testTag("opencode_status_pill"),
    shape = RoundedCornerShape(999.dp),
    color = containerColor,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ModelSelectorChip(
  activeModel: AiModelEntity?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.testTag("top_model_selector"),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.AutoAwesome,
        contentDescription = "Active AI model",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = activeModel?.displayName ?: "Select Model",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false),
      )
      if (activeModel?.isFreeTier == true) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "FREE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
          )
        }
      }
      Icon(
        imageVector = Icons.Filled.KeyboardArrowDown,
        contentDescription = "Switch model",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSelectorBottomSheet(
  models: List<AiModelEntity>,
  activeModel: AiModelEntity?,
  onSelectModel: (AiModelEntity) -> Unit,
  onManageModels: () -> Unit,
  onDismiss: () -> Unit,
) {
  val enabledModels = remember(models) { models.filter { it.isEnabled } }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "Select Active Model",
            style = MaterialTheme.typography.titleLarge,
          )
          Text(
            text = "Ordered by free-tier & fallback priority",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        TextButton(
          onClick = {
            onDismiss()
            onManageModels()
          },
          modifier = Modifier.testTag("sheet_manage_models_btn"),
        ) {
          Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Manage")
        }
      }

      Spacer(Modifier.height(12.dp))

      if (enabledModels.isEmpty()) {
        Text(
          text = "No enabled models. Open Model Manager to enable or discover models.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 16.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(enabledModels, key = { it.id }) { model ->
            val selected = model.id == activeModel?.id
            val provider = ProviderType.fromId(model.providerId)
            val inCooldown = model.rateLimitedUntil > System.currentTimeMillis()
            Surface(
              onClick = {
                onSelectModel(model)
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant,
              border =
                BorderStroke(
                  width = if (selected) 1.5.dp else 1.dp,
                  color =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                ),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = model.displayName,
                      style = MaterialTheme.typography.titleSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (model.isFreeTier) {
                      Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                      ) {
                        Text(
                          text = "FREE",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                      }
                    }
                    if (inCooldown) {
                      Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                      ) {
                        Text(
                          text = "COOLDOWN",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onTertiaryContainer,
                          modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text = "${provider.displayName} • ${model.modelId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (selected) {
                  Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun WorkspaceSidebar(
  projects: List<ProjectEntity>,
  activeProject: ProjectEntity?,
  conversations: List<ConversationEntity>,
  activeConversation: ConversationEntity?,
  activeTab: WorkspaceTab,
  openCodeStatus: OpenCodeStatus,
  onSelectProject: (ProjectEntity) -> Unit,
  onDeleteProject: (Long) -> Unit,
  onNewProjectClick: () -> Unit,
  onOpenFolderClick: () -> Unit,
  onSelectConversation: (ConversationEntity) -> Unit,
  onDeleteConversation: (Long) -> Unit,
  onNewConversationClick: () -> Unit,
  onNavigateTab: (WorkspaceTab) -> Unit,
  onSyncOpenCode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxHeight(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier =
        Modifier.fillMaxHeight()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
      // Brand Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Bolt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          Column {
            Text(
              text = "OpenCode",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Companion",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        IconButton(
          onClick = onSyncOpenCode,
          modifier = Modifier.testTag("sidebar_sync_opencode_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Sync,
            contentDescription = "Sync with OpenCode server",
            tint =
              if (openCodeStatus.state == ConnectionState.CONNECTED)
                MaterialTheme.colorScheme.secondary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      // Quick Navigation Pills
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SidebarNavItem(
          label = "Chat Workbench",
          icon = Icons.Filled.ChatBubble,
          selected = activeTab == WorkspaceTab.CHAT,
          onClick = { onNavigateTab(WorkspaceTab.CHAT) },
          testTag = "nav_chat_tab",
        )
        SidebarNavItem(
          label = "Project Context & Files",
          icon = Icons.Filled.Memory,
          selected = activeTab == WorkspaceTab.PROJECT_MEMORY,
          onClick = { onNavigateTab(WorkspaceTab.PROJECT_MEMORY) },
          testTag = "nav_context_tab",
        )
        SidebarNavItem(
          label = "AI Model Manager",
          icon = Icons.Filled.Tune,
          selected = activeTab == WorkspaceTab.MODELS,
          onClick = { onNavigateTab(WorkspaceTab.MODELS) },
          testTag = "nav_models_tab",
        )
        SidebarNavItem(
          label = "API Keys & OpenCode",
          icon = Icons.Filled.Settings,
          selected = activeTab == WorkspaceTab.API_SETTINGS,
          onClick = { onNavigateTab(WorkspaceTab.API_SETTINGS) },
          testTag = "nav_api_tab",
        )
      }

      HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
      )

      // Projects Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "PROJECTS (${projects.size})",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          IconButton(
            onClick = onOpenFolderClick,
            modifier = Modifier.size(36.dp).testTag("sidebar_open_folder_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.FolderOpen,
              contentDescription = "Open local project folder",
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onNewProjectClick,
            modifier = Modifier.size(36.dp).testTag("sidebar_new_project_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "New project",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      LazyColumn(
        modifier = Modifier.weight(0.45f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
      ) {
        if (projects.isEmpty()) {
          item {
            Text(
              text = "No projects yet. Create or open a folder to preserve context.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(8.dp),
            )
          }
        } else {
          items(projects, key = { it.id }) { proj ->
            val selected = proj.id == activeProject?.id
            Surface(
              onClick = { onSelectProject(proj) },
              shape = RoundedCornerShape(10.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (selected) Icons.Filled.FolderOpen else Icons.Outlined.Folder,
                  contentDescription = null,
                  tint =
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = proj.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (proj.localPath.isNotBlank()) {
                    Text(
                      text = proj.localPath,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                IconButton(
                  onClick = { onDeleteProject(proj.id) },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete project",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
      )

      // Conversations Header
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "CONVERSATIONS (${conversations.size})",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(
          onClick = onNewConversationClick,
          modifier = Modifier.size(36.dp).testTag("sidebar_new_chat_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "New conversation",
            modifier = Modifier.size(18.dp),
          )
        }
      }

      LazyColumn(
        modifier = Modifier.weight(0.55f).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
      ) {
        if (conversations.isEmpty()) {
          item {
            Text(
              text = "Start a chat to persist history in SQLite.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(8.dp),
            )
          }
        } else {
          items(conversations, key = { it.id }) { conv ->
            val selected = conv.id == activeConversation?.id
            Surface(
              onClick = { onSelectConversation(conv) },
              shape = RoundedCornerShape(10.dp),
              color =
                if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector =
                    if (selected) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                  contentDescription = null,
                  tint =
                    if (selected) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = conv.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (!conv.activeModelId.isNullOrBlank()) {
                    Text(
                      text = conv.activeModelId,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                IconButton(
                  onClick = { onDeleteConversation(conv.id) },
                  modifier = Modifier.size(28.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete conversation",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SidebarNavItem(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  NavigationDrawerItem(
    label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
    selected = selected,
    onClick = onClick,
    modifier = Modifier.height(44.dp).testTag(testTag),
    shape = RoundedCornerShape(10.dp),
    colors =
      NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        selectedIconColor = MaterialTheme.colorScheme.primary,
        selectedTextColor = MaterialTheme.colorScheme.onSurface,
        unselectedContainerColor = MaterialTheme.colorScheme.surface,
      ),
  )
}

/**
 * Renders assistant responses with crisp monospace fenced code blocks and 1-tap Copy.
 */
@Composable
fun CodeAwareMessageText(
  content: String,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  val segments = remember(content) { parseMarkdownSegments(content) }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (seg in segments) {
      if (seg.isCode) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.background,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                  .padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = seg.language.ifBlank { "code" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Row(
                modifier =
                  Modifier.clip(RoundedCornerShape(6.dp))
                    .clickable { clipboard.setText(AnnotatedString(seg.text)) }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = "Copy code",
                  modifier = Modifier.size(13.dp),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "Copy",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .horizontalScroll(rememberScrollState())
                  .padding(10.dp)
            ) {
              Text(
                text = seg.text,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }
          }
        }
      } else if (seg.text.isNotBlank()) {
        Text(
          text = seg.text.trim(),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

private data class MessageSegment(val text: String, val isCode: Boolean, val language: String = "")

private fun parseMarkdownSegments(input: String): List<MessageSegment> {
  val result = mutableListOf<MessageSegment>()
  val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
  var lastIndex = 0
  for (match in regex.findAll(input)) {
    if (match.range.first > lastIndex) {
      result += MessageSegment(input.substring(lastIndex, match.range.first), isCode = false)
    }
    result +=
      MessageSegment(
        text = match.groupValues[2].trimEnd(),
        isCode = true,
        language = match.groupValues[1],
      )
    lastIndex = match.range.last + 1
  }
  if (lastIndex < input.length) {
    result += MessageSegment(input.substring(lastIndex), isCode = false)
  }
  return result.ifEmpty { listOf(MessageSegment(input, isCode = false)) }
}

@Composable
fun NewProjectDialog(
  onDismiss: () -> Unit,
  onCreate: (name: String, path: String, stack: String, instructions: String, memory: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var path by remember { mutableStateOf("~/projects/") }
  var stack by remember { mutableStateOf("") }
  var instructions by remember { mutableStateOf("") }
  var memory by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Create Coding Project") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Project Name") },
          placeholder = { Text("e.g. OpenCode Billing API") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_project_name_input"),
        )
        OutlinedTextField(
          value = path,
          onValueChange = { path = it },
          label = { Text("Local Workspace Path") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = stack,
          onValueChange = { stack = it },
          label = { Text("Tech Stack (optional)") },
          placeholder = { Text("Kotlin, Compose, SQLite, TypeScript") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = instructions,
          onValueChange = { instructions = it },
          label = { Text("Persistent Instructions") },
          placeholder = { Text("Rules preserved across every model switch...") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = memory,
          onValueChange = { memory = it },
          label = { Text("Initial Task / Context Memory") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isNotBlank()) {
            onCreate(name, path, stack, instructions, memory)
            onDismiss()
          }
        },
        enabled = name.isNotBlank(),
        modifier = Modifier.testTag("confirm_create_project_btn"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
