package com.example.bug_tracker_android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bug_tracker_android.data.local.IssueEntity
import com.example.bug_tracker_android.data.local.IssueStatus
import com.example.bug_tracker_android.data.local.SyncState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IssueListScreen(
    issues: List<IssueEntity>?,
    failedCount: Int,
    busy: Boolean,
    error: String?,
    syncing: Boolean,
    syncQueued: Boolean,
    manualSyncFailed: Boolean,
    statusFilter: IssueStatus?,
    onStatusFilterChange: (IssueStatus?) -> Unit,
    onCreate: () -> Unit,
    onOpen: (IssueEntity) -> Unit,
    onSync: () -> Unit,
    onRetry: () -> Unit,
) {
    val visibleIssues = if (statusFilter == null) issues else issues?.filter { it.status == statusFilter }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bug Tracker") },
                actions = {
                    TextButton(onClick = onSync, enabled = !syncQueued) {
                        Text(
                            when {
                                syncing -> "Syncing…"
                                syncQueued -> "Sync queued"
                                else -> "Sync now"
                            },
                        )
                    }
                },
            )
        },
    ) { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onCreate, enabled = !busy) { Text("New issue") }
                if (failedCount > 0) {
                    TextButton(onClick = onRetry, enabled = !busy) { Text("Retry failed ($failedCount)") }
                }
            }
            if (error != null) {
                Text(error, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error)
            }
            if (manualSyncFailed) {
                Text(
                    "Sync could not finish. Check that the server is running, then try again.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("All") },
                )
                IssueStatus.entries.forEach { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { onStatusFilterChange(status) },
                        label = { Text(status.label()) },
                    )
                }
            }
            when {
                visibleIssues == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                visibleIssues.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (issues.isNullOrEmpty()) "No issues yet" else "No issues match this status")
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visibleIssues, key = { it.id }) { issue ->
                        Card(onClick = { onOpen(issue) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(issue.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${issue.priority.label()} priority · ${issue.status.label()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                if (issue.description.isNotBlank()) {
                                    Text(issue.description, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    text = when (issue.syncState) {
                                        SyncState.PENDING -> "Pending sync"
                                        SyncState.SYNCED -> "Synced"
                                        SyncState.FAILED -> "Sync failed"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (issue.syncState == SyncState.FAILED) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun Enum<*>.label(): String =
    name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
