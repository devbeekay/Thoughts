package com.beekay.thoughts.voice

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Shows download progress / errors for the on-demand speech model. Place once near the root. */
@Composable
fun ModelDownloadDialog() {
    val state by VoiceModel.state.collectAsStateWithLifecycle()
    when (val s = state) {
        is ModelState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Downloading voice model") },
            text = {
                Column {
                    Text(if (s.progress < 0f) "Unpacking…" else "One-time download, about 40 MB. It runs offline afterwards.")
                    if (s.progress < 0f) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {}
        )
        is ModelState.Failed -> AlertDialog(
            onDismissRequest = VoiceModel::dismissError,
            title = { Text("Voice model unavailable") },
            text = { Text(s.message + "\nCheck your connection and try voice capture again.") },
            confirmButton = { TextButton(onClick = VoiceModel::dismissError) { Text("OK") } }
        )
        else -> Unit
    }
}
