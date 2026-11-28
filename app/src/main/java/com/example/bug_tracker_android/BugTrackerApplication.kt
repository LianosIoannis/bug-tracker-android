package com.example.bug_tracker_android

import android.app.Application
import androidx.room.Room
import com.example.bug_tracker_android.data.IssueRepository
import com.example.bug_tracker_android.data.local.BugTrackerDatabase
import com.example.bug_tracker_android.data.remote.IssueApi
import com.example.bug_tracker_android.sync.IssueSyncWorker
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class BugTrackerApplication : Application() {
    val repository by lazy {
        val database = Room.databaseBuilder(
            this, BugTrackerDatabase::class.java, "bug-tracker.db",
        ).build()
        val api = Retrofit.Builder()
            .baseUrl(BuildConfig.ISSUE_API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(IssueApi::class.java)
        IssueRepository(database, api) { IssueSyncWorker.enqueue(this) }
    }

    override fun onCreate() {
        super.onCreate()
        IssueSyncWorker.schedulePeriodic(this)
    }
}
