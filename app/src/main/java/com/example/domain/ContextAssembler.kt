package com.example.domain

import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.ProjectEntity
import com.example.data.local.ProjectFileEntity
import com.example.data.remote.ChatTurn

object ContextAssembler {
  fun buildSystemPrompt(
    project: ProjectEntity?,
    conversation: ConversationEntity?,
    files: List<ProjectFileEntity>,
  ): String {
    val sections = mutableListOf<String>()
    sections +=
      "You are an expert AI coding assistant inside OpenCode Companion. " +
        "Continue the coding session seamlessly using the preserved project memory, instructions, and conversation history below."

    if (project != null) {
      val meta = buildString {
        appendLine("## Active Project")
        appendLine("- Name: ${project.name}")
        if (project.localPath.isNotBlank()) appendLine("- Path: ${project.localPath}")
        if (project.techStack.isNotBlank()) appendLine("- Stack: ${project.techStack}")
      }.trim()
      sections += meta

      if (project.systemInstructions.isNotBlank()) {
        sections += "## Persistent Project Instructions\n${project.systemInstructions.trim()}"
      }
      if (project.memorySummary.isNotBlank()) {
        sections += "## Project Memory & Architecture\n${project.memorySummary.trim()}"
      }
      if (project.taskProgress.isNotBlank()) {
        sections += "## Ongoing Project Tasks & Progress\n${project.taskProgress.trim()}"
      }
    }

    if (conversation != null && conversation.unfinishedTaskNote.isNotBlank()) {
      sections += "## Current Conversation Unfinished Task\n${conversation.unfinishedTaskNote.trim()}"
    }

    if (files.isNotEmpty()) {
      val filesSection = buildString {
        appendLine("## Tracked Project Files (${files.size})")
        for (file in files.take(8)) {
          appendLine("- `${file.relativePath.ifBlank { file.fileName }}`")
          if (file.summaryNote.isNotBlank()) {
            appendLine("  Summary: ${file.summaryNote.trim()}")
          }
          if (file.contentPreview.isNotBlank()) {
            appendLine("  Snippet:\n```\n${file.contentPreview.take(1200)}\n```")
          }
        }
      }.trim()
      sections += filesSection
    }

    return sections.joinToString("\n\n")
  }

  fun buildChatTurns(
    persistedMessages: List<MessageEntity>,
    latestUserPrompt: String,
  ): List<ChatTurn> {
    val turns = mutableListOf<ChatTurn>()
    for (msg in persistedMessages) {
      if (msg.isError) continue
      when (msg.role) {
        MessageRole.USER.name -> turns += ChatTurn(role = "user", content = msg.content)
        MessageRole.ASSISTANT.name -> turns += ChatTurn(role = "assistant", content = msg.content)
      }
    }
    if (turns.lastOrNull()?.role != "user" || turns.lastOrNull()?.content != latestUserPrompt) {
      turns += ChatTurn(role = "user", content = latestUserPrompt)
    }
    // Keep last 24 turns to stay safely within free-tier context windows while preserving deep history
    return if (turns.size > 24) turns.takeLast(24) else turns
  }
}
