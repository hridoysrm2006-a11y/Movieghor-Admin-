package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.repository.SmartAnalyticsInsight
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AiChatMessage

@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    chatState: UiState<Unit>,
    insightsState: UiState<SmartAnalyticsInsight?>,
    platformSnapshotText: String,
    onSendPrompt: (String) -> Unit,
    onGenerateInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputPrompt by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Audit catalog gaps & missing streams",
        "Draft a moderation policy for anonymous posts",
        "Recommend homepage section order for higher retention",
        "Summarize urgent reports & admin tasks"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AdminSectionHeader(
            title = "AI Admin Assistant & Smart Insights",
            subtitle = "Powered by Firebase AI Logic (Gemini 4 Hydrogen + 3.5 Flash-Lite failover)",
            actionLabel = "Run Insights",
            actionIcon = Icons.Default.Insights,
            onActionClick = onGenerateInsights
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Structured Smart Analytics Insights Card
            item {
                when (insightsState) {
                    is UiState.Loading -> EnterpriseCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text("Analyzing live MovieGhor metrics with Gemini…")
                        }
                    }
                    is UiState.Error -> ErrorStateCard(
                        message = insightsState.message,
                        onRetry = onGenerateInsights
                    )
                    is UiState.Success -> {
                        val insight = insightsState.data
                        if (insight != null) {
                            EnterpriseCard(borderColor = VioletPrimary) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Smart Analytics Insights", style = MaterialTheme.typography.titleMedium)
                                    StatusBadge("Score ${insight.healthScore}/100")
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(insight.executiveSummary, style = MaterialTheme.typography.bodyMedium)
                                if (insight.keyFindings.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Key Findings", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                    insight.keyFindings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (insight.recommendedActions.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Recommended Actions", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                                    insight.recommendedActions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                }
                                if (insight.riskAlerts.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Risk Alerts", style = MaterialTheme.typography.labelLarge, color = AmberWarning)
                                    insight.riskAlerts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = RoseError) }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Prompt Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickPrompts) { prompt ->
                        AssistChip(
                            onClick = { onSendPrompt(prompt) },
                            label = { Text(prompt) },
                            leadingIcon = {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Ask the MovieGhor AI Copilot",
                        description = "Get streaming diagnostics, catalog audit plans, release notes, or moderation guidance grounded in your live Firestore snapshot.\n\nCurrent Snapshot: $platformSnapshotText",
                        icon = Icons.Default.AutoAwesome
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    EnterpriseCard(
                        borderColor = if (msg.isUser) ElectricCyan.copy(alpha = 0.45f) else VioletPrimary.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (msg.isUser) "Administrator" else "MovieGhor AI Copilot",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (msg.isUser) ElectricCyan else VioletPrimary
                            )
                            if (msg.isStreaming) {
                                Text("Streaming…", style = MaterialTheme.typography.labelSmall, color = AmberWarning)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = msg.text.ifBlank { "Thinking…" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (chatState is UiState.Error) {
                item {
                    ErrorStateCard(message = chatState.message)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputPrompt,
                onValueChange = { inputPrompt = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_prompt_input"),
                placeholder = { Text("Ask Gemini about catalog, streams, or operations…") },
                maxLines = 3
            )
            IconButton(
                onClick = {
                    val q = inputPrompt.trim()
                    if (q.isNotEmpty()) {
                        inputPrompt = ""
                        onSendPrompt(q)
                    }
                },
                enabled = chatState !is UiState.Loading && inputPrompt.isNotBlank(),
                modifier = Modifier.testTag("ai_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send prompt", tint = VioletPrimary)
            }
        }
    }
}
