package com.example.bug_tracker_android

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.WorkInfo
import com.example.bug_tracker_android.sync.IssueSyncWorker
import com.example.bug_tracker_android.ui.IssueEditorScreen
import com.example.bug_tracker_android.ui.IssueListScreen
import com.example.bug_tracker_android.ui.IssueViewModel
import com.example.bug_tracker_android.ui.theme.BugtrackerandroidTheme

class MainActivity : ComponentActivity() {
    private val requestLocalNetwork = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) IssueSyncWorker.enqueueManual(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as BugTrackerApplication).repository
        val manualWork = IssueSyncWorker.observeManualWork(this)
        setContent {
            BugtrackerandroidTheme {
                val model: IssueViewModel = viewModel(factory = IssueViewModel.factory(repository))
                val editor by model.editor.collectAsStateWithLifecycle()
                val busy by model.busy.collectAsStateWithLifecycle()
                val error by model.error.collectAsStateWithLifecycle()
                val draft = editor

                if (draft == null) {
                    val issues by model.issues.collectAsStateWithLifecycle(initialValue = null)
                    val failedCount by model.failedCount.collectAsStateWithLifecycle(initialValue = 0)
                    val statusFilter by model.statusFilter.collectAsStateWithLifecycle()
                    val work by manualWork.collectAsStateWithLifecycle(initialValue = emptyList())
                    val syncing = work.any { it.state == WorkInfo.State.RUNNING }
                    val syncQueued = work.any { !it.state.isFinished }
                    IssueListScreen(
                        issues, failedCount, busy, error,
                        syncing = syncing,
                        syncQueued = syncQueued,
                        manualSyncFailed = !syncQueued && work.any { it.state == WorkInfo.State.FAILED },
                        statusFilter = statusFilter,
                        onStatusFilterChange = model::filterByStatus,
                        onCreate = model::openNew,
                        onOpen = model::openIssue,
                        onSync = ::syncNow,
                        onRetry = model::retryFailed,
                    )
                } else {
                    BackHandler { model.closeEditor() }
                    key(draft.id) {
                        IssueEditorScreen(
                            draft, busy, error,
                            onChange = model::updateEditor,
                            onClose = model::closeEditor,
                            onSave = model::save,
                            onDelete = model::delete,
                        )
                    }
                }
            }
        }
        if (savedInstanceState == null && needsLocalNetworkPermission()) {
            requestLocalNetwork.launch(LOCAL_NETWORK_PERMISSION)
        }
    }

    override fun onStart() {
        super.onStart()
        if (!needsLocalNetworkPermission()) IssueSyncWorker.enqueue(this)
    }

    private fun syncNow() {
        if (needsLocalNetworkPermission()) {
            requestLocalNetwork.launch(LOCAL_NETWORK_PERMISSION)
        } else {
            IssueSyncWorker.enqueueManual(this)
        }
    }

    private fun needsLocalNetworkPermission() =
        BuildConfig.DEBUG && Build.VERSION.SDK_INT >= 37 &&
            BuildConfig.ISSUE_API_BASE_URL.startsWith("http://") &&
            checkSelfPermission(LOCAL_NETWORK_PERMISSION) != PackageManager.PERMISSION_GRANTED

    companion object {
        private const val LOCAL_NETWORK_PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}
