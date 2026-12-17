package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.unwrapFirestoreError
import com.example.data.repository.CommunityAndUsersRepository
import com.example.domain.model.CommentRecord
import com.example.domain.model.CommunityPost
import com.example.domain.model.EndUserRecord
import com.example.domain.model.ModerationReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CommunityUsersViewModel(
    private val repo: CommunityAndUsersRepository
) : ViewModel() {

    val usersState: StateFlow<UiState<List<EndUserRecord>>> = repo.observeUsers()
        .map<List<EndUserRecord>, UiState<List<EndUserRecord>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load users"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val postsState: StateFlow<UiState<List<CommunityPost>>> = repo.observePosts()
        .map<List<CommunityPost>, UiState<List<CommunityPost>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load community posts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val commentsState: StateFlow<UiState<List<CommentRecord>>> = repo.observeComments()
        .map<List<CommentRecord>, UiState<List<CommentRecord>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load comments"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reportsState: StateFlow<UiState<List<ModerationReport>>> = repo.observeReports()
        .map<List<ModerationReport>, UiState<List<ModerationReport>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load reports"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()
    fun clearFeedback() { _feedback.value = null }

    fun saveUser(user: EndUserRecord) {
        viewModelScope.launch {
            repo.saveUser(user)
                .onSuccess { _feedback.value = "User '${user.displayName}' saved." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun performUserAction(
        userId: String,
        newStatus: String? = null,
        verified: Boolean? = null,
        forceLogout: Boolean = false,
        adminNotes: String? = null
    ) {
        viewModelScope.launch {
            repo.updateUserAccountAction(userId, newStatus, verified, forceLogout, adminNotes)
                .onSuccess { _feedback.value = "User account updated." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            repo.deleteUser(userId)
                .onSuccess { _feedback.value = "User deleted." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun savePost(post: CommunityPost) {
        viewModelScope.launch {
            repo.savePost(post)
                .onSuccess { _feedback.value = "Community post updated." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun moderateComment(commentId: String, status: String) {
        viewModelScope.launch {
            repo.updateCommentStatus(commentId, status)
                .onSuccess { _feedback.value = "Comment marked as $status." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }

    fun saveReport(report: ModerationReport) {
        viewModelScope.launch {
            repo.saveReport(report)
                .onSuccess { _feedback.value = "Report updated (${report.status})." }
                .onFailure { _feedback.value = "Error: ${it.localizedMessage}" }
        }
    }
}
