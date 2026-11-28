package com.example.bug_tracker_android.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface IssueDao {
    @Query("SELECT * FROM issues WHERE isDeleted = 0 ORDER BY createdAt DESC, id")
    fun observeIssues(): Flow<List<IssueEntity>>

    @Query("SELECT COUNT(*) FROM issues WHERE syncState = 'FAILED'")
    fun observeFailedCount(): Flow<Int>

    @Query("SELECT * FROM issues WHERE id = :id")
    suspend fun find(id: String): IssueEntity?

    @Upsert
    suspend fun upsert(issue: IssueEntity)

    @Query("SELECT * FROM issues WHERE syncState = 'PENDING' ORDER BY createdAt, id")
    suspend fun pendingIssues(): List<IssueEntity>

    @Query("SELECT * FROM issues WHERE syncState = 'SYNCED'")
    suspend fun syncedIssues(): List<IssueEntity>

    @Query("UPDATE issues SET syncState = :state WHERE id = :id AND localRevision = :revision")
    suspend fun setSyncState(id: String, revision: Long, state: SyncState)

    @Query("DELETE FROM issues WHERE id = :id AND localRevision = :revision")
    suspend fun remove(id: String, revision: Long)

    @Query("UPDATE issues SET syncState = 'PENDING' WHERE syncState = 'FAILED'")
    suspend fun retryFailed()
}
