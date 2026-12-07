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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.AiModelEntity
import com.example.data.local.ProviderType

private enum class ModelFilter {
  ALL,
  FREE_ONLY,
  ENABLED,
}

@Composable
fun ModelManagerScreen(
  models: List<AiModelEntity>,
  preferFreeTier: Boolean,
  autoSwitchOnQuota: Boolean,
  isDiscovering: Boolean,
  onSetPreferFreeTier: (Boolean) -> Unit,
  onSetAutoSwitchOnQuota: (Boolean) -> Unit,
  onDiscoverModels: () -> Unit,
  onToggleModelEnabled: (AiModelEntity, Boolean) -> Unit,
  onSetDefaultModel: (AiModelEntity) -> Unit,
  onMovePriority: (AiModelEntity, Boolean) -> Unit,
  onClearCooldown: (AiModelEntity) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var filter by remember { mutableStateOf(ModelFilter.ALL) }
  val filtered =
    remember(models, filter) {
      when (filter) {
        ModelFilter.ALL -> models
        ModelFilter.FREE_ONLY -> models.filter { it.isFreeTier }
        ModelFilter.ENABLED -> models.filter { it.isEnabled }
      }
    }

  Column(modifier = modifier.fillMaxSize().navigationBarsPadding()) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("models_back_btn")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to chat")
        }
        Column {
          Text("AI Model Manager", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "${models.count { it.isEnabled }} enabled • ${models.count { it.isFreeTier }} free-tier",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Button(
        onClick = onDiscoverModels,
        enabled = !isDiscovering,
        modifier = Modifier.testTag("discover_models_btn"),
      ) {
        if (isDiscovering) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text("Discover")
      }
    }

    // Policy Toggles Card
    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Prioritize Free-Tier Models", style = MaterialTheme.typography.titleSmall)
            Text(
              "Place zero-cost models first in automatic selection",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = preferFreeTier,
            onCheckedChange = onSetPreferFreeTier,
            modifier = Modifier.testTag("prefer_free_switch"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Auto-Switch on Quota / Rate Limit", style = MaterialTheme.typography.titleSmall)
            Text(
              "Continue seamlessly with full context on next compatible model",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoSwitchOnQuota,
            onCheckedChange = onSetAutoSwitchOnQuota,
            modifier = Modifier.testTag("auto_switch_switch"),
          )
        }
      }
    }

    // Filters
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = filter == ModelFilter.ALL,
        onClick = { filter = ModelFilter.ALL },
        label = { Text("All (${models.size})") },
      )
      FilterChip(
        selected = filter == ModelFilter.FREE_ONLY,
        onClick = { filter = ModelFilter.FREE_ONLY },
        label = { Text("Free Tier") },
      )
      FilterChip(
        selected = filter == ModelFilter.ENABLED,
        onClick = { filter = ModelFilter.ENABLED },
        label = { Text("Enabled") },
      )
    }

    // Model Priority List
    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      itemsIndexed(filtered, key = { _, item -> item.id }) { index, model ->
        val provider = ProviderType.fromId(model.providerId)
        val inCooldown = model.rateLimitedUntil > System.currentTimeMillis()
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surface,
          border =
            BorderStroke(
              width = if (model.isDefault) 1.5.dp else 1.dp,
              color =
                if (model.isDefault) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            ),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "#${index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = model.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  if (model.isFreeTier) {
                    Surface(
                      shape = RoundedCornerShape(6.dp),
                      color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                      Text(
                        text = "FREE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                  text = "${provider.displayName} • ${model.modelId} • ${formatContext(model.contextWindow)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Switch(
                checked = model.isEnabled,
                onCheckedChange = { onToggleModelEnabled(model, it) },
              )
            }

            Spacer(Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                IconButton(
                  onClick = { onSetDefaultModel(model) },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    imageVector =
                      if (model.isDefault) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Set as default model",
                    tint =
                      if (model.isDefault) MaterialTheme.colorScheme.tertiary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = if (model.isDefault) "Default" else "Set default",
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (model.isDefault) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (inCooldown) {
                  Spacer(Modifier.width(8.dp))
                  TextButton(onClick = { onClearCooldown(model) }) {
                    Text("Reset Cooldown", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              Row {
                IconButton(
                  onClick = { onMovePriority(model, true) },
                  enabled = index > 0,
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = "Increase fallback priority",
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(
                  onClick = { onMovePriority(model, false) },
                  enabled = index < filtered.lastIndex,
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ArrowDownward,
                    contentDescription = "Decrease fallback priority",
                    modifier = Modifier.size(18.dp),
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

private fun formatContext(tokens: Int): String {
  return when {
    tokens >= 1_000_000 -> "${tokens / 1_000_000}M ctx"
    tokens >= 1_000 -> "${tokens / 1_000}K ctx"
    else -> "$tokens ctx"
  }
}
