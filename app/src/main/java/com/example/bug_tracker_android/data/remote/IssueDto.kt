package com.example.bug_tracker_android.data.remote

import com.example.bug_tracker_android.data.local.IssueEntity
import com.example.bug_tracker_android.data.local.IssueStatus
import com.example.bug_tracker_android.data.local.Priority
import com.example.bug_tracker_android.data.local.SyncState
import com.google.gson.annotations.SerializedName

data class IssueDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("priority") val priority: String,
    @SerializedName("status") val status: String,
    @SerializedName("createdAt") val createdAt: Long,
) {
    fun toEntity() = IssueEntity(
        id, title, description, Priority.valueOf(priority), IssueStatus.valueOf(status), createdAt,
        syncState = SyncState.SYNCED,
    )
}

fun IssueEntity.toDto() = IssueDto(id, title, description, priority.name, status.name, createdAt)
