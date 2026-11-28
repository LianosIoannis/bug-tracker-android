package com.example.bug_tracker_android.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [IssueEntity::class], version = 1, exportSchema = false)
abstract class BugTrackerDatabase : RoomDatabase() {
    abstract fun issues(): IssueDao
}
