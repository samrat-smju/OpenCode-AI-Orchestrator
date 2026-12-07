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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ApiKeyEntity
import com.example.data.local.ProviderType
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.ui.ConnectionState
import com.example.ui.OpenCodeStatus

@Composable
fun ApiSettingsScreen(
  settings: UserSettings,
  openCodeStatus: OpenCodeStatus,
  apiKeys: List<ApiKeyEntity>,
  testingKeyId: Long?,
  maskKey: (String) -> String,
  decryptKey: (String) -> String,
  onSaveOpenCodeConfig: (url: String, username: String, password: String, autoDetect: Boolean) -> Unit,
  onSyncOpenCode: () -> Unit,
  onAddApiKey: (ProviderType, String, String, String, Boolean) -> Unit,
  onToggleKeyEnabled: (ApiKeyEntity, Boolean) -> Unit,
  onTestApiKey: (ApiKeyEntity) -> Unit,
  onDeleteApiKey: (Long) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var serverUrl by remember(settings.openCodeUrl) { mutableStateOf(settings.openCodeUrl) }
  var serverUser by remember(settings.openCodeUsername) { mutableStateOf(settings.openCodeUsername) }
  var serverPass by remember(settings.openCodePassword) { mutableStateOf(settings.openCodePassword) }
  var autoDetect by remember(settings.autoDetectOpenCode) { mutableStateOf(settings.autoDetectOpenCode) }
  var showServerPass by remember { mutableStateOf(false) }
  var showAddKeyDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chat")
        }
        Column {
          Text("API Keys & OpenCode Server", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "Encrypted with Android Keystore AES-256-GCM",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Button(
        onClick = { showAddKeyDialog = true },
        modifier = Modifier.testTag("add_api_key_btn"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Key")
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // OpenCode Local Server Card
      item(key = "opencode_server_card") {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Local OpenCode Server", style = MaterialTheme.typography.titleMedium)
                val statusText =
                  when (openCodeStatus.state) {
                    ConnectionState.CONNECTED ->
                      "Connected (${openCodeStatus.version ?: "healthy"}, ${openCodeStatus.latencyMs}ms)"
                    ConnectionState.CHECKING -> "Checking server health..."
                    ConnectionState.OFFLINE ->
                      "Offline (${openCodeStatus.errorMessage ?: "Start `opencode serve`"})"
                  }
                Text(
                  text = statusText,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (openCodeStatus.state == ConnectionState.CONNECTED)
                      MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            OutlinedTextField(
              value = serverUrl,
              onValueChange = { serverUrl = it },
              label = { Text("Server URL") },
              placeholder = { Text("http://127.0.0.1:4096") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("opencode_url_input"),
            )

            // Quick presets for local device / emulator host
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = serverUrl == "http://127.0.0.1:4096",
                onClick = { serverUrl = "http://127.0.0.1:4096" },
                label = { Text("127.0.0.1:4096") },
              )
              FilterChip(
                selected = serverUrl == "http://10.0.2.2:4096",
                onClick = { serverUrl = "http://10.0.2.2:4096" },
                label = { Text("Host (10.0.2.2)") },
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = serverUser,
                onValueChange = { serverUser = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = serverPass,
                onValueChange = { serverPass = it },
                label = { Text("Password (optional)") },
                singleLine = true,
                visualTransformation =
                  if (showServerPass) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                  IconButton(onClick = { showServerPass = !showServerPass }) {
                    Icon(
                      imageVector =
                        if (showServerPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                      contentDescription = "Toggle password visibility",
                    )
                  }
                },
                modifier = Modifier.weight(1.3f),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("Auto-detect server status", style = MaterialTheme.typography.bodyMedium)
              Switch(checked = autoDetect, onCheckedChange = { autoDetect = it })
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = { onSaveOpenCodeConfig(serverUrl, serverUser, serverPass, autoDetect) },
                modifier = Modifier.weight(1f).testTag("save_opencode_btn"),
              ) {
                Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save & Test")
              }
              OutlinedButton(
                onClick = onSyncOpenCode,
                modifier = Modifier.weight(1f).testTag("sync_opencode_btn"),
              ) {
                Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sync Projects")
              }
            }
          }
        }
      }

      // API Keys Header
      item(key = "api_keys_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "PROVIDER API KEYS (${apiKeys.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (apiKeys.isEmpty()) {
        item(key = "empty_keys") {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No API Keys Configured Yet",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text =
                  "Add keys for Gemini, Groq, Cerebras, OpenRouter, NVIDIA NIM, or Hugging Face to test connections, discover free models, and enable automatic fallback.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(apiKeys, key = { it.id }) { key ->
          val provider = ProviderType.fromId(key.providerId)
          var revealed by remember(key.id) { mutableStateOf(false) }
          val testing = testingKeyId == key.id

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = key.label,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    ) {
                      Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = if (revealed) decryptKey(key.encryptedKey) else maskKey(key.encryptedKey),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Switch(
                  checked = key.isEnabled,
                  onCheckedChange = { onToggleKeyEnabled(key, it) },
                )
              }

              if (!key.lastTestStatus.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector =
                      if (key.lastTestSuccess == true) Icons.Filled.CheckCircle
                      else Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint =
                      if (key.lastTestSuccess == true) MaterialTheme.colorScheme.secondary
                      else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      "${key.lastTestStatus}" +
                        (key.lastTestLatencyMs?.let { " (${it}ms)" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (key.lastTestSuccess == true) MaterialTheme.colorScheme.secondary
                      else MaterialTheme.colorScheme.error,
                  )
                }
              }

              Spacer(Modifier.height(10.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = { onTestApiKey(key) },
                  enabled = !testing,
                ) {
                  if (testing) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(
                      Icons.Filled.NetworkCheck,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                  Spacer(Modifier.width(6.dp))
                  Text(if (testing) "Testing..." else "Test Connection")
                }

                IconButton(onClick = { revealed = !revealed }) {
                  Icon(
                    imageVector = if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (revealed) "Hide key" else "Reveal key",
                  )
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = { onDeleteApiKey(key.id) }) {
                  Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete API key",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }

      // Theme Mode Selector
      item(key = "appearance_card") {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                  selected = settings.themeMode == mode,
                  onClick = { onSetThemeMode(mode) },
                  shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                ) {
                  Text(
                    text =
                      when (mode) {
                        ThemeMode.DARK -> "Dark"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.SYSTEM -> "System"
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

  if (showAddKeyDialog) {
    AddApiKeyDialog(
      openCodeConnected = openCodeStatus.state == ConnectionState.CONNECTED,
      onDismiss = { showAddKeyDialog = false },
      onSave = { provider, label, key, baseUrl, sync ->
        onAddApiKey(provider, label, key, baseUrl, sync)
        showAddKeyDialog = false
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddApiKeyDialog(
  openCodeConnected: Boolean,
  onDismiss: () -> Unit,
  onSave: (ProviderType, String, String, String, Boolean) -> Unit,
) {
  var selectedProvider by remember { mutableStateOf(ProviderType.GEMINI) }
  var providerMenuExpanded by remember { mutableStateOf(false) }
  var label by remember { mutableStateOf("") }
  var rawKey by remember { mutableStateOf("") }
  var baseUrl by remember(selectedProvider) { mutableStateOf(selectedProvider.defaultBaseUrl) }
  var syncToOpenCode by remember { mutableStateOf(openCodeConnected) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add Provider API Key") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(
          expanded = providerMenuExpanded,
          onExpandedChange = { providerMenuExpanded = !providerMenuExpanded },
        ) {
          OutlinedTextField(
            value = selectedProvider.displayName,
            onValueChange = {},
            readOnly = true,
            label = { Text("AI Provider") },
            trailingIcon = {
              ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerMenuExpanded)
            },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
          )
          ExposedDropdownMenu(
            expanded = providerMenuExpanded,
            onDismissRequest = { providerMenuExpanded = false },
          ) {
            ProviderType.entries.forEach { provider ->
              DropdownMenuItem(
                text = {
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(provider.displayName)
                    if (provider.supportsFreeTier) {
                      Text(
                        text = "(Free Tier)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                },
                onClick = {
                  selectedProvider = provider
                  baseUrl = provider.defaultBaseUrl
                  providerMenuExpanded = false
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Key Label") },
          placeholder = { Text("e.g. ${selectedProvider.displayName} Free Key #1") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = rawKey,
          onValueChange = { rawKey = it },
          label = { Text("API Key") },
          placeholder = { Text(selectedProvider.keyHint) },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("api_key_value_input"),
        )

        OutlinedTextField(
          value = baseUrl,
          onValueChange = { baseUrl = it },
          label = { Text("Base URL") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (openCodeConnected) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Checkbox(
              checked = syncToOpenCode,
              onCheckedChange = { syncToOpenCode = it },
            )
            Text(
              text = "Also sync key to connected OpenCode server",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(selectedProvider, label, rawKey, baseUrl, syncToOpenCode) },
        enabled = rawKey.isNotBlank(),
        modifier = Modifier.testTag("save_api_key_confirm_btn"),
      ) {
        Text("Encrypt & Save")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
