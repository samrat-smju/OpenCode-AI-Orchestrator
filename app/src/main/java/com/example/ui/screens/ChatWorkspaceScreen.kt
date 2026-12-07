package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AiModelEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.local.ProviderType
import com.example.domain.ModelSwitchNotice
import com.example.ui.components.CodeAwareMessageText

@Composable
fun ChatWorkspaceScreen(
  activeProject: ProjectEntity?,
  activeConversation: ConversationEntity?,
  messages: List<MessageEntity>,
  projectFiles: List<ProjectFileEntity>,
  activeModel: AiModelEntity?,
  hasConfiguredKeys: Boolean,
  openCodeOnline: Boolean,
  isSending: Boolean,
  switchBanner: ModelSwitchNotice?,
  onDismissSwitchBanner: () -> Unit,
  onSendMessage: (String) -> Unit,
  onAttachCodeFile: () -> Unit,
  onOpenProjectMemory: () -> Unit,
  onOpenApiSettings: () -> Unit,
  onCreateProject: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var promptInput by rememberSaveable { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Persistent Project Context Strip
    if (activeProject != null) {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clickable { onOpenProjectMemory() }
            .testTag("project_context_strip"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Memory,
            contentDescription = "Project memory",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = activeProject.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (activeConversation != null) {
                Text(
                  text = "• ${activeConversation.title}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            val subInfo = buildString {
              if (projectFiles.isNotEmpty()) append("${projectFiles.size} file(s) in context")
              if (activeProject.taskProgress.isNotBlank()) {
                if (isNotEmpty()) append(" • ")
                append("Task: ${activeProject.taskProgress.lines().first().take(48)}")
              }
              if (isEmpty()) {
                append("Tap to set persistent instructions, memory & unfinished tasks")
              }
            }
            Text(
              text = subInfo,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
          ) {
            Text(
              text = "Memory",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    // Automatic Model Switch Banner
    AnimatedVisibility(
      visible = switchBanner != null,
      enter = expandVertically(),
      exit = shrinkVertically(),
    ) {
      if (switchBanner != null) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          modifier = Modifier.fillMaxWidth().testTag("model_switch_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.SwapHoriz,
              contentDescription = "Automatic model switch",
              tint = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Auto-switched: ${switchBanner.fromDisplayName} -> ${switchBanner.toDisplayName}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              Text(
                text = "${switchBanner.reason} • Full conversation & project context preserved",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
              )
            }
            IconButton(onClick = onDismissSwitchBanner) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Dismiss notification",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }
    }

    // Main Message Feed or Onboarding Empty State
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      if (messages.isEmpty()) {
        WorkspaceEmptyState(
          hasProject = activeProject != null,
          hasConfiguredKeys = hasConfiguredKeys,
          openCodeOnline = openCodeOnline,
          onCreateProject = onCreateProject,
          onOpenApiSettings = onOpenApiSettings,
          modifier = Modifier.align(Alignment.Center),
        )
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(messages, key = { it.id }) { msg ->
            MessageBubble(message = msg)
          }
          if (isSending) {
            item(key = "typing_indicator") {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 8.dp),
              ) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                )
                Text(
                  text =
                    "Routing prompt via ${activeModel?.displayName ?: "auto-selected model"}...",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Bottom Composer
    Surface(
      tonalElevation = 3.dp,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
      modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding(),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onAttachCodeFile,
            modifier = Modifier.size(48.dp).testTag("attach_file_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.AttachFile,
              contentDescription = "Attach project file to context",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          OutlinedTextField(
            value = promptInput,
            onValueChange = { promptInput = it },
            placeholder = {
              Text(
                text =
                  if (activeProject != null) "Continue coding on ${activeProject.name}..."
                  else "Ask OpenCode or start a coding task...",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            modifier = Modifier.weight(1f).testTag("chat_prompt_input"),
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
              ),
          )

          Surface(
            onClick = {
              if (promptInput.isNotBlank() && !isSending) {
                val text = promptInput
                promptInput = ""
                onSendMessage(text)
              }
            },
            enabled = promptInput.isNotBlank() && !isSending,
            shape = RoundedCornerShape(14.dp),
            color =
              if (promptInput.isNotBlank() && !isSending) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp).testTag("send_message_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (isSending) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.Send,
                  contentDescription = "Send prompt",
                  tint =
                    if (promptInput.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun MessageBubble(message: MessageEntity) {
  when (message.role) {
    MessageRole.USER.name -> {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
          shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.widthIn(max = 560.dp),
        ) {
          Text(
            text = message.content,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          )
        }
      }
    }
    MessageRole.SYSTEM_SWITCH.name -> {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.SwapHoriz,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = message.content,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
    }
    else -> {
      val containerColor =
        if (message.isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
      val borderColor =
        if (message.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

      Surface(
        shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (message.isError) {
              Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Execution Notice",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
              )
            } else {
              val providerName =
                message.providerId?.let { ProviderType.fromId(it).displayName } ?: "Assistant"
              Text(
                text = providerName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              if (!message.modelId.isNullOrBlank()) {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                  Text(
                    text = message.modelId,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(Modifier.weight(1f))
              if (message.latencyMs != null) {
                Text(
                  text = "${message.latencyMs}ms",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          Spacer(Modifier.height(8.dp))
          CodeAwareMessageText(content = message.content)
          if (!message.routedVia.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Via ${message.routedVia}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WorkspaceEmptyState(
  hasProject: Boolean,
  hasConfiguredKeys: Boolean,
  openCodeOnline: Boolean,
  onCreateProject: () -> Unit,
  onOpenApiSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.widthIn(max = 520.dp).padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_workspace_hero_1796244704637),
      contentDescription = "OpenCode workspace illustration",
      contentScale = ContentScale.Crop,
      modifier =
        Modifier.fillMaxWidth()
          .height(150.dp)
          .clip(RoundedCornerShape(16.dp)),
    )
    Text(
      text = "Never Lose Coding Context",
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text =
        "Connect your local OpenCode server or add free-tier API keys (Gemini, Groq, Cerebras, OpenRouter, NVIDIA NIM, Hugging Face). Your chat history, project memory, and unfinished tasks stay persisted in SQLite across every model switch.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (!hasConfiguredKeys && !openCodeOnline) {
        Button(
          onClick = onOpenApiSettings,
          modifier = Modifier.weight(1f).testTag("empty_configure_keys_btn"),
        ) {
          Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("API & OpenCode")
        }
      }
      if (!hasProject) {
        OutlinedButton(
          onClick = onCreateProject,
          modifier = Modifier.weight(1f).testTag("empty_new_project_btn"),
        ) {
          Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("New Project")
        }
      }
    }
  }
}
