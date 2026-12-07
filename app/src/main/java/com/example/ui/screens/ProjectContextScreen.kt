package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ConversationEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ProjectContextScreen(
  project: ProjectEntity?,
  conversation: ConversationEntity?,
  files: List<ProjectFileEntity>,
  onSaveMemory: (
    project: ProjectEntity,
    name: String,
    localPath: String,
    techStack: String,
    instructions: String,
    memorySummary: String,
    taskProgress: String,
  ) -> Unit,
  onSaveTaskNote: (String) -> Unit,
  onAttachFile: () -> Unit,
  onRemoveFile: (Long) -> Unit,
  onCreateProject: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  Column(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("context_back_btn")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chat")
        }
        Column {
          Text("Project Context & Memory", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "Restored automatically whenever models switch",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (project == null) {
      Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text("No active project selected", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(
          text = "Create or open a project to store persistent coding instructions, memory, and files.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Button(onClick = onCreateProject) { Text("Create Project") }
      }
      return@Column
    }

    var name by remember(project.id) { mutableStateOf(project.name) }
    var path by remember(project.id) { mutableStateOf(project.localPath) }
    var stack by remember(project.id) { mutableStateOf(project.techStack) }
    var instructions by remember(project.id) { mutableStateOf(project.systemInstructions) }
    var memorySummary by remember(project.id) { mutableStateOf(project.memorySummary) }
    var taskProgress by remember(project.id) { mutableStateOf(project.taskProgress) }
    var convTaskNote by remember(conversation?.id) {
      mutableStateOf(conversation?.unfinishedTaskNote ?: "")
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "project_fields") {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Project Identity & Memory", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Project Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = path,
              onValueChange = { path = it },
              label = { Text("Local Path / Workspace") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = stack,
              onValueChange = { stack = it },
              label = { Text("Tech Stack") },
              placeholder = { Text("Kotlin, Compose, Room, Node.js...") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = instructions,
              onValueChange = { instructions = it },
              label = { Text("Persistent System Instructions") },
              placeholder = { Text("Coding conventions, architecture constraints, rules...") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth().testTag("project_instructions_input"),
            )
            OutlinedTextField(
              value = memorySummary,
              onValueChange = { memorySummary = it },
              label = { Text("Project Memory & Architecture Notes") },
              placeholder = { Text("Key modules, API contracts, design decisions...") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
              value = taskProgress,
              onValueChange = { taskProgress = it },
              label = { Text("Unfinished Tasks & Coding Progress") },
              placeholder = { Text("What is completed and what needs work next...") },
              minLines = 2,
              maxLines = 5,
              modifier = Modifier.fillMaxWidth(),
            )

            if (conversation != null) {
              OutlinedTextField(
                value = convTaskNote,
                onValueChange = { convTaskNote = it },
                label = { Text("Current Conversation Task Note (${conversation.title})") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Button(
              onClick = {
                onSaveMemory(project, name, path, stack, instructions, memorySummary, taskProgress)
                if (conversation != null) onSaveTaskNote(convTaskNote)
              },
              modifier = Modifier.fillMaxWidth().testTag("save_project_memory_btn"),
            ) {
              Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Persistent Context")
            }
          }
        }
      }

      item(key = "files_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "TRACKED PROJECT FILES (${files.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onAttachFile,
            modifier = Modifier.testTag("context_attach_file_btn"),
          ) {
            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Attach File")
          }
        }
      }

      if (files.isEmpty()) {
        item(key = "no_files") {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text =
                "No files attached yet. Attach source files via Android's document picker so every model receives your real code context.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        items(files, key = { it.id }) { file ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Filled.Description,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = file.fileName,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { onRemoveFile(file.id) }) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Remove file from context",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
              if (file.contentPreview.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = file.contentPreview.take(260),
                  fontFamily = JetBrainsMonoFontFamily,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 4,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}
