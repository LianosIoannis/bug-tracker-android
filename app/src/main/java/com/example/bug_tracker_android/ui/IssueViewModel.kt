package com.example.bug_tracker_android.ui

import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.bug_tracker_android.data.IssueRepository
import com.example.bug_tracker_android.data.local.IssueEntity
import com.example.bug_tracker_android.data.local.IssueStatus
import com.example.bug_tracker_android.data.local.Priority
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal const val MAX_TITLE_LENGTH = 120
internal const val MAX_DESCRIPTION_LENGTH = 4000

data class IssueDraft(
    val id: String,
    val editing: Boolean,
    val createdAt: Long,
    val title: String = "",
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val status: IssueStatus = IssueStatus.OPEN,
)

class IssueViewModel(
    private val repository: IssueRepository,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val issues = repository.issues
    val failedCount = repository.failedCount
    val statusFilter = savedState.getStateFlow<IssueStatus?>(STATUS_FILTER_KEY, null)

    private val _editor = MutableStateFlow(savedState.get<Bundle>(EDITOR_KEY)?.toDraft())
    val editor = _editor.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun filterByStatus(status: IssueStatus?) {
        savedState[STATUS_FILTER_KEY] = status
    }

    fun openNew() {
        if (_busy.value) return
        setEditor(IssueDraft(UUID.randomUUID().toString(), false, System.currentTimeMillis()))
    }

    fun openIssue(issue: IssueEntity) {
        if (_busy.value) return
        setEditor(
            IssueDraft(
                issue.id, true, issue.createdAt, issue.title,
                issue.description, issue.priority, issue.status,
            ),
        )
    }

    fun updateEditor(draft: IssueDraft) {
        if (!_busy.value && _editor.value?.id == draft.id) setEditor(draft)
    }

    fun closeEditor() {
        if (!_busy.value) setEditor(null)
    }

    fun save() {
        val draft = _editor.value ?: return
        val title = draft.title.trim()
        if (title.isEmpty()) {
            _error.value = "Enter an issue title."
            return
        }
        runLocalAction("Could not save the issue. Try again.") {
            val saved = repository.save(
                IssueEntity(draft.id, title, draft.description, draft.priority, draft.status, draft.createdAt),
                editing = draft.editing,
            )
            if (saved) setEditor(null)
            else _error.value = "This issue was deleted while you were editing it."
        }
    }

    fun delete() {
        val draft = _editor.value?.takeIf { it.editing } ?: return
        runLocalAction("Could not delete the issue. Try again.") {
            repository.delete(draft.id)
            setEditor(null)
        }
    }

    fun retryFailed() = runLocalAction("Could not queue the failed changes. Try again.") {
        repository.retryFailed()
    }

    private fun runLocalAction(errorMessage: String, action: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _error.value = errorMessage
            } finally {
                _busy.value = false
            }
        }
    }

    private fun setEditor(draft: IssueDraft?) {
        savedState[EDITOR_KEY] = draft?.let {
            bundleOf(
                "id" to it.id,
                "editing" to it.editing,
                "createdAt" to it.createdAt,
                "title" to it.title,
                "description" to it.description,
                "priority" to it.priority.name,
                "status" to it.status.name,
            )
        }
        _editor.value = draft
        _error.value = null
    }

    private fun Bundle.toDraft(): IssueDraft? {
        val id = getString("id") ?: return null
        return IssueDraft(
            id = id,
            editing = getBoolean("editing"),
            createdAt = getLong("createdAt"),
            title = getString("title").orEmpty(),
            description = getString("description").orEmpty(),
            priority = Priority.valueOf(getString("priority", Priority.MEDIUM.name)),
            status = IssueStatus.valueOf(getString("status", IssueStatus.OPEN.name)),
        )
    }

    companion object {
        private const val EDITOR_KEY = "issue-editor"
        private const val STATUS_FILTER_KEY = "issue-status-filter"

        fun factory(repository: IssueRepository) = viewModelFactory {
            initializer { IssueViewModel(repository, createSavedStateHandle()) }
        }
    }
}
