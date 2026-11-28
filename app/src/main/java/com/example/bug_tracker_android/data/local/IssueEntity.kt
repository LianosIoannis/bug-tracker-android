package com.example.bug_tracker_android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Priority { LOW, MEDIUM, HIGH }
enum class IssueStatus { OPEN, IN_PROGRESS, CLOSED }
enum class SyncState { PENDING, SYNCED, FAILED }

@Entity(tableName = "issues")
data class IssueEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: IssueStatus,
    val createdAt: Long,
    val syncState: SyncState = SyncState.PENDING,
    val isDeleted: Boolean = false,
    val localRevision: Long = 1,
)
