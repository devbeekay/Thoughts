package com.beekay.thoughts.ui.screens

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import coil3.compose.AsyncImage
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.util.ImageStore
import com.beekay.thoughts.util.encryptThought
import com.beekay.thoughts.voice.DictationSession
import com.beekay.thoughts.voice.VoiceModel
import com.beekay.thoughts.viewmodel.ThoughtViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val dateFormat = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddThoughtScreen(vm: ThoughtViewModel, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    val editing = remember { vm.selectedThought.value }
    var text by rememberSaveable { mutableStateOf(editing?.thought ?: "") }
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    // Offline dictation (Vosk). `partial` is the live, not-yet-final phrase.
    var listening by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }
    val session = remember { mutableStateOf<DictationSession?>(null) }

    fun stopDictation() {
        session.value?.stop()
        session.value = null
        listening = false
        partial = ""
    }

    fun startDictation() {
        if (listening) return
        listening = true
        scope.launch {
            try {
                val model = VoiceModel.get(context)
                val s = DictationSession(
                    context, model,
                    onPartial = { partial = it },
                    onFinal = { phrase ->
                        partial = ""
                        if (phrase.isNotBlank()) {
                            text = if (text.isBlank()) phrase else text.trimEnd() + " " + phrase
                        }
                    },
                    onError = { msg ->
                        Toast.makeText(context, "Voice: $msg", Toast.LENGTH_LONG).show()
                        stopDictation()
                    }
                )
                session.value = s
                s.start()
            } catch (e: Exception) {
                Toast.makeText(context, "Voice unavailable: ${e.message}", Toast.LENGTH_LONG).show()
                stopDictation()
            }
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startDictation()
        else Toast.makeText(context, "Microphone permission is needed for dictation", Toast.LENGTH_LONG).show()
    }

    DisposableEffect(Unit) { onDispose { session.value?.stop() } }

    fun save() {
        if (text.trim().isEmpty()) {
            Toast.makeText(context, "Thought cannot be empty", Toast.LENGTH_LONG).show()
            return
        }
        if (saving) return
        if (listening) stopDictation()
        saving = true
        scope.launch {
            val now = LocalDateTime.now().format(dateFormat)
            val encrypted = encryptThought(text)
            val thought: Thought
            if (editing != null) {
                thought = editing.copy(thought = encrypted, updatedOn = now)
            } else {
                var fileName: String? = null
                val uri = imageUri
                if (uri != null) {
                    fileName = withContext(Dispatchers.IO) { ImageStore.copyFromUri(context, uri) }
                    if (fileName == null) {
                        Toast.makeText(context, "Could not save image", Toast.LENGTH_LONG).show()
                        saving = false
                        return@launch
                    }
                }
                thought = Thought(
                    thought = encrypted,
                    createdOn = now,
                    updatedOn = now,
                    imgSource = fileName,
                    starred = false
                )
            }
            vm.insertThought(thought)
            vm.selectedThought.value = null
            keyboard?.hide()
            onDone()
        }
    }

    val previewModel: Any? = imageUri
        ?: editing?.imgSource?.takeIf { it.isNotEmpty() }?.let { ImageStore.file(context, it) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (editing == null) "Add Thought" else "Edit Thought") },
                navigationIcon = {
                    IconButton(onClick = {
                        keyboard?.hide()
                        onDone()
                    }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (editing == null) {
                        IconButton(onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add Photo", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(onClick = {
                        if (listening) {
                            stopDictation()
                        } else if (androidx.core.content.ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            startDictation()
                        } else {
                            micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }) {
                        if (listening) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop dictation", tint = MaterialTheme.colorScheme.primary)
                        } else {
                            Icon(Icons.Filled.Mic, contentDescription = "Dictate", tint = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    IconButton(onClick = ::save) {
                        Icon(Icons.Filled.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .padding(horizontal = 18.dp)
                .fillMaxSize()
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = { Text("Enter your thought here") },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )
            if (listening) {
                Text(
                    text = if (partial.isBlank()) "Listening…" else partial,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
            if (previewModel != null) {
                Spacer(Modifier.height(12.dp))
                AsyncImage(
                    model = previewModel,
                    contentDescription = "Picked Image",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
