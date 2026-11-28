# Bug Tracker Android

A Kotlin and Jetpack Compose app for creating, viewing, editing, and deleting issue tickets offline. Room stores issues on the device. Retrofit and WorkManager sync them with a Node.js Express server backed by SQLite.

## Project structure

```text
.
├── app/src/main/java/com/example/bug_tracker_android/
│   ├── MainActivity.kt
│   ├── BugTrackerApplication.kt
│   ├── ui/
│   │   ├── IssueListScreen.kt
│   │   ├── IssueEditorScreen.kt
│   │   └── IssueViewModel.kt
│   ├── data/
│   │   ├── local/
│   │   │   ├── IssueEntity.kt
│   │   │   ├── IssueDao.kt
│   │   │   └── BugTrackerDatabase.kt
│   │   ├── remote/
│   │   │   ├── IssueApi.kt
│   │   │   └── IssueDto.kt
│   │   └── IssueRepository.kt
│   └── sync/
│       └── IssueSyncWorker.kt
└── server/
    ├── package.json
    ├── package-lock.json
    ├── index.js       # Express API routes
    └── db.js          # SQLite schema and queries
```

## API

| Method and path | Action |
| --- | --- |
| `GET /issues` | List issues |
| `PUT /issues/:id` | Create or update an issue by its Android-generated UUID |
| `DELETE /issues/:id` | Delete an issue by UUID |

## Run locally

Use Node.js 22.13 or newer. From the repository root in PowerShell:

```powershell
cd server
npm.cmd ci
npm.cmd start
```

Run the Android debug build from Android Studio on an emulator. It connects to `http://10.0.2.2:3000/`, which maps to the development computer. On Android 17, grant the local network permission when prompted. Override the URL with the Gradle property `issueApiBaseUrl` to use another server.

## Try offline sync

1. Enter a title in the editor and rotate the device. The draft should remain.
2. Disconnect the emulator from the network. Create and edit issues, then reopen the app to check that the saved changes are still there. Delete an issue and check it disappears from the list.
3. Reconnect with the backend stopped, then start it. WorkManager retries temporary failures with exponential backoff. Check that the remaining issues show **Synced** and match `GET /issues`.

Room stores saved changes and pending deletions. The editor keeps unfinished fields in `SavedStateHandle` for rotation and system-driven recreation. When two devices edit the same issue, the last write accepted by the server wins.

Tap **Sync now** to request a fresh attempt without waiting for the automatic retry delay. The request stays queued if the emulator is offline.

Use **All**, **Open**, **In progress**, or **Closed** to filter the issues stored on the device. The filter works offline.

## Git workflow

The stable branch is `master`. The hotfix branch `hotfix/sync-error-feedback` started at `v1.0` and shipped in `v1.0.1`. The feature branch `feature/filter-issues-by-status` added offline status filters for `v1.1`.

With GitHub configured as `origin`, use `git push -u origin <branch>` to publish a branch and `git push origin <tag>` to publish a release snapshot.
