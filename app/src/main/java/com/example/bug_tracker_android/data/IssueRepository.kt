package com.example.bug_tracker_android.data

import androidx.room.withTransaction
import com.example.bug_tracker_android.data.local.BugTrackerDatabase
import com.example.bug_tracker_android.data.local.IssueEntity
import com.example.bug_tracker_android.data.local.SyncState
import com.example.bug_tracker_android.data.remote.IssueApi
import com.example.bug_tracker_android.data.remote.toDto
import retrofit2.HttpException

class IssueRepository(
    private val database: BugTrackerDatabase,
    private val api: IssueApi,
    private val scheduleSync: () -> Unit,
) {
    private val dao = database.issues()
    val issues = dao.observeIssues()
    val failedCount = dao.observeFailedCount()

    suspend fun save(issue: IssueEntity, editing: Boolean): Boolean {
        val saved = database.withTransaction {
            val existing = dao.find(issue.id)
            if (existing?.isDeleted == true || (editing && existing == null)) {
                return@withTransaction false
            }
            dao.upsert(
                issue.copy(
                    createdAt = existing?.createdAt ?: issue.createdAt,
                    localRevision = (existing?.localRevision ?: 0) + 1,
                ),
            )
            true
        }
        if (saved) scheduleSync()
        return saved
    }

    suspend fun delete(id: String) {
        val deleted = database.withTransaction {
            val issue = dao.find(id) ?: return@withTransaction false
            dao.upsert(
                issue.copy(
                    isDeleted = true,
                    syncState = SyncState.PENDING,
                    localRevision = issue.localRevision + 1,
                ),
            )
            true
        }
        if (deleted) scheduleSync()
    }

    suspend fun retryFailed() {
        dao.retryFailed()
        scheduleSync()
    }

    suspend fun synchronize() {
        for (issue in dao.pendingIssues()) {
            try {
                if (issue.isDeleted) {
                    api.deleteIssue(issue.id)
                    dao.remove(issue.id, issue.localRevision)
                } else {
                    api.putIssue(issue.id, issue.toDto())
                    dao.setSyncState(issue.id, issue.localRevision, SyncState.SYNCED)
                }
            } catch (error: HttpException) {
                if (error.code() !in 400..499 || error.isRetryable()) throw error
                dao.setSyncState(issue.id, issue.localRevision, SyncState.FAILED)
            }
        }

        val remoteIssues = api.fetchIssues().map { it.toEntity() }
        val remoteIds = remoteIssues.mapTo(mutableSetOf()) { it.id }
        database.withTransaction {
            for (remote in remoteIssues) {
                val local = dao.find(remote.id)
                if (local == null || local.syncState == SyncState.SYNCED) {
                    dao.upsert(remote.copy(localRevision = local?.localRevision ?: 1))
                }
            }
            for (local in dao.syncedIssues()) {
                if (local.id !in remoteIds) dao.remove(local.id, local.localRevision)
            }
        }
    }
}

internal fun HttpException.isRetryable(): Boolean =
    code() in 500..599 || code() in listOf(408, 425, 429)
