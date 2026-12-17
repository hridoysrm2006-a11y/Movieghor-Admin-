package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.example.core.UiState
import com.example.core.unwrapFirestoreError
import com.example.data.repository.AiAdminRepository
import com.example.data.repository.ApiPingResult
import com.example.data.repository.OperationsRepository
import com.example.data.repository.SmartAnalyticsInsight
import com.example.domain.model.ManagedRecord
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

class OperationsViewModel(
    private val opsRepo: OperationsRepository,
    private val aiRepo: AiAdminRepository
) : ViewModel() {

    private fun observe(collection: String): StateFlow<UiState<List<ManagedRecord>>> =
        opsRepo.observeRecords(collection)
            .map<List<ManagedRecord>, UiState<List<ManagedRecord>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error) ?: throw error
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $collection"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val homepageSectionsState = observe("homepage_config")
    val categoriesState = observe("categories")
    val notificationsState = observe("notifications")
    val movieRequestsState = observe("movie_requests")
    val supportTicketsState = observe("support_tickets")
    val analyticsEventsState = observe("analytics_events")
    val appConfigState = observe("app_config")
    val adminTasksState = observe("admin_tasks")

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _apiPingResult = MutableStateFlow<ApiPingResult?>(null)
    val apiPingResult: StateFlow<ApiPingResult?> = _apiPingResult.asStateFlow()

    private val _dbCountsState = MutableStateFlow<UiState<Map<String, Int>>>(UiState.Success(emptyMap()))
    val dbCountsState: StateFlow<UiState<Map<String, Int>>> = _dbCountsState.asStateFlow()

    private val _exportedCollectionJson = MutableStateFlow<Pair<String, String>?>(null)
    val exportedCollectionJson: StateFlow<Pair<String, String>?> = _exportedCollectionJson.asStateFlow()

    // AI Assistant & Smart Insights
    private val _chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiChatMessage>> = _chatMessages.asStateFlow()

    private val _chatState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val chatState: StateFlow<UiState<Unit>> = _chatState.asStateFlow()

    private val _insightsState = MutableStateFlow<UiState<SmartAnalyticsInsight?>>(UiState.Success(null))
    val insightsState: StateFlow<UiState<SmartAnalyticsInsight?>> = _insightsState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    fun clearFeedback() { _feedback.value = null }
    fun clearExport() { _exportedCollectionJson.value = null }

    fun saveManagedRecord(collection: String, record: ManagedRecord, explicitId: String? = null) {
        viewModelScope.launch {
            opsRepo.saveRecord(collection, record, explicitId)
                .onSuccess { _feedback.value = "'${record.title}' saved to $collection." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteManagedRecord(collection: String, docId: String, label: String) {
        viewModelScope.launch {
            opsRepo.deleteRecord(collection, docId, label)
                .onSuccess { _feedback.value = "Removed from $collection." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun swapOrder(collection: String, first: ManagedRecord, second: ManagedRecord) {
        viewModelScope.launch {
            opsRepo.swapOrder(collection, first, second)
                .onFailure { _feedback.value = "Reorder error: ${it.localizedMessage}" }
        }
    }

    fun refreshDatabaseCounts() {
        viewModelScope.launch {
            _dbCountsState.value = UiState.Loading
            val cols = listOf(
                "admins", "admin_roles", "admin_audit_logs", "movies", "series",
                "seasons", "episodes", "anime", "stream_sources", "users",
                "community_posts", "comments", "reports", "homepage_config",
                "categories", "notifications", "movie_requests", "support_tickets",
                "analytics_events", "app_config", "admin_tasks"
            )
            opsRepo.fetchCollectionCounts(cols)
                .onSuccess { _dbCountsState.value = UiState.Success(it) }
                .onFailure { _dbCountsState.value = UiState.Error(it.localizedMessage ?: "Failed to inspect database") }
        }
    }

    fun exportCollection(collection: String) {
        viewModelScope.launch {
            opsRepo.exportCollectionJson(collection)
                .onSuccess { json -> _exportedCollectionJson.value = collection to json }
                .onFailure { _feedback.value = "Export failed: ${it.localizedMessage}" }
        }
    }

    fun testEndpointConnection(url: String) {
        viewModelScope.launch {
            _feedback.value = "Testing connection to $url…"
            val res = opsRepo.pingExternalEndpoint(url)
            _apiPingResult.value = res
            _feedback.value = if (res.ok) "Connected: ${res.detail}" else "Endpoint check failed: ${res.detail}"
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearAppImageCache(context: Context) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val loader = Coil.imageLoader(context.applicationContext)
                loader.memoryCache?.clear()
                loader.diskCache?.clear()
            }
            _feedback.value = "Cleared local Coil memory and disk image cache."
        }
    }

    fun sendAiPrompt(prompt: String, platformContext: String) {
        if (prompt.isBlank()) return
        val userMsgId = "u_${System.currentTimeMillis()}"
        val modelMsgId = "m_${System.currentTimeMillis() + 1}"
        val contextualPrompt = "$prompt\n\n[Live MovieGhor Admin Snapshot]\n$platformContext"

        _chatMessages.value = _chatMessages.value +
            AiChatMessage(userMsgId, isUser = true, text = prompt) +
            AiChatMessage(modelMsgId, isUser = false, text = "", isStreaming = true)
        _chatState.value = UiState.Loading

        viewModelScope.launch {
            try {
                var finalReply = ""
                aiRepo.streamAssistantReply(chatHistory.toList(), contextualPrompt).collect { partial ->
                    finalReply = partial
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == modelMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
                _chatMessages.value = _chatMessages.value.map { msg ->
                    if (msg.id == modelMsgId) msg.copy(text = finalReply, isStreaming = false) else msg
                }
                chatHistory.add(content("user") { text(prompt) })
                chatHistory.add(content("model") { text(finalReply) })
                _chatState.value = UiState.Success(Unit)
            } catch (e: TimeoutCancellationException) {
                Log.e("OperationsVM", "AI Assistant timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == modelMsgId && it.text.isBlank() }
                _chatState.value = UiState.Error("Gemini request timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OperationsVM", "AI Assistant failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == modelMsgId && it.text.isBlank() }
                _chatState.value = UiState.Error(e.localizedMessage ?: "AI Assistant request failed.")
            }
        }
    }

    fun generateSmartInsights(metricsSummary: String) {
        viewModelScope.launch {
            _insightsState.value = UiState.Loading
            try {
                val insight = aiRepo.generateSmartInsights(metricsSummary)
                _insightsState.value = UiState.Success(insight)
            } catch (e: TimeoutCancellationException) {
                _insightsState.value = UiState.Error("Insights generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("OperationsVM", "Smart insights failed", e)
                _insightsState.value = UiState.Error(e.localizedMessage ?: "Failed to generate smart insights.")
            }
        }
    }
}
