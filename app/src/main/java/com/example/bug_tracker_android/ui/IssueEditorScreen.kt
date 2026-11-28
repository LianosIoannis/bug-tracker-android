package com.example.bug_tracker_android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.bug_tracker_android.data.local.IssueStatus
import com.example.bug_tracker_android.data.local.Priority
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueEditorScreen(
    draft: IssueDraft,
    busy: Boolean,
    error: String?,
    onChange: (IssueDraft) -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (draft.editing) "Edit issue" else "New issue") },
                navigationIcon = { TextButton(onClick = onClose, enabled = !busy) { Text("Back") } },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).imePadding()
                .verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onChange(draft.copy(title = it.take(MAX_TITLE_LENGTH))) },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true,
            )
            OutlinedTextField(
                value = draft.description,
                onValueChange = { onChange(draft.copy(description = it.take(MAX_DESCRIPTION_LENGTH))) },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                minLines = 3,
            )
            ChoiceMenu("Priority", draft.priority, Priority.entries, !busy) {
                onChange(draft.copy(priority = it))
            }
            ChoiceMenu("Status", draft.status, IssueStatus.entries, !busy) {
                onChange(draft.copy(status = it))
            }
            if (draft.editing) {
                val date = DateFormat.getDateTimeInstance().format(Date(draft.createdAt))
                Text("Created $date", style = MaterialTheme.typography.bodySmall)
            }
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onSave, enabled = !busy) { Text("Save") }
                if (draft.editing) {
                    TextButton(onClick = { confirmingDelete = true }, enabled = !busy) { Text("Delete") }
                }
            }
        }
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("Delete this issue?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingDelete = false
                    onDelete()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmingDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun <T : Enum<T>> ChoiceMenu(
    label: String,
    selected: T,
    options: List<T>,
    enabled: Boolean,
    onSelect: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled) {
            Text("$label: ${selected.label()}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option.label()) }, onClick = {
                    expanded = false
                    onSelect(option)
                })
            }
        }
    }
}
