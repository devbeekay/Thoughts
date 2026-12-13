package com.beekay.thoughts.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.Manifest
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.beekay.thoughts.model.Thought
import com.beekay.thoughts.ui.theme.Accent
import com.beekay.thoughts.ui.theme.SearchTeal
import com.beekay.thoughts.ui.theme.SelectTint
import com.beekay.thoughts.ui.theme.StarYellow
import com.beekay.thoughts.ui.thoughts.ThoughtsTransfer
import com.beekay.thoughts.util.ImageStore
import com.beekay.thoughts.util.linkify
import com.beekay.thoughts.util.AppLock
import com.beekay.thoughts.util.canUseFingerprint
import com.beekay.thoughts.util.rememberAppUnlock
import com.beekay.thoughts.voice.VoiceSettings
import com.beekay.thoughts.voice.WakeWordService
import com.beekay.thoughts.viewmodel.ThoughtViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThoughtsScreen(
    vm: ThoughtViewModel,
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    onEdit: () -> Unit,
    onAddReminder: () -> Unit,
    onReminders: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (unlocked, unlock) = rememberAppUnlock()
    var changePin by remember { mutableStateOf(false) }
    var fingerprintOn by remember { mutableStateOf(AppLock.isFingerprintEnabled(context)) }

    val thoughts by vm.thoughts.collectAsStateWithLifecycle()
    val onlyStarred by vm.onlyStarred.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()

    var searchOpen by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    var menuOpen by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    val selected = thoughts.firstOrNull { it.id == selectedId }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ThoughtsTransfer.importZip(context, uri) }
            }
            result.onSuccess {
                vm.insertThoughts(it)
                Toast.makeText(context, "Imported ${it.size} thoughts", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Import failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { ThoughtsTransfer.exportZip(context, uri, vm.allThoughtsDecrypted()) }
            }
            result.onSuccess {
                Toast.makeText(context, "Exported $it thoughts", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Voice capture (always-listening wake-word service)
    val voiceRunning by WakeWordService.running.collectAsStateWithLifecycle()
    var phraseDialog by remember { mutableStateOf(false) }
    val voicePermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result[Manifest.permission.RECORD_AUDIO] == true) WakeWordService.start(context)
        else Toast.makeText(context, "Microphone permission is needed for voice capture", Toast.LENGTH_LONG).show()
    }
    fun toggleVoiceCapture() {
        if (voiceRunning) {
            WakeWordService.stop(context)
        } else if (androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            WakeWordService.start(context)
        } else {
            voicePermissions.launch(
                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
            )
        }
    }

    if (phraseDialog) {
        var phrase by remember { mutableStateOf(VoiceSettings.wakePhrase(context)) }
        AlertDialog(
            onDismissRequest = { phraseDialog = false },
            title = { Text("Wake phrase") },
            text = {
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it },
                    singleLine = true,
                    label = { Text("e.g. hey thoughts") }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = phrase.isNotBlank(),
                    onClick = {
                        VoiceSettings.setWakePhrase(context, phrase)
                        phraseDialog = false
                        if (voiceRunning) {
                            WakeWordService.stop(context)
                            WakeWordService.start(context)
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { phraseDialog = false }) { Text("Cancel") } }
        )
    }

    BackHandler(enabled = selected != null) { selectedId = null }
    BackHandler(enabled = selected == null && fabExpanded) { fabExpanded = false }
    BackHandler(enabled = selected == null && !fabExpanded && searchOpen) {
        searchOpen = false
        vm.query.value = ""
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                when {
                    selected != null -> TopAppBar(
                        title = { Text("1 selected") },
                        navigationIcon = {
                            IconButton(onClick = { selectedId = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        },
                        actions = {
                            IconButton(onClick = {
                                vm.deleteThought(selected)
                                ImageStore.delete(context, selected.imgSource)
                                selectedId = null
                            }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                            IconButton(onClick = {
                                vm.selectedThought.value = selected
                                selectedId = null
                                onEdit()
                            }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Thought", selected.thought))
                                selectedId = null
                            }) { Icon(Icons.Default.ContentCopy, contentDescription = "Copy") }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color(0xFF333333),
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )

                    searchOpen -> {
                        val focus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { focus.requestFocus() }
                        TopAppBar(
                            title = {
                                TextField(
                                    value = query,
                                    onValueChange = { vm.query.value = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focus),
                                    singleLine = true,
                                    placeholder = { Text("Search Thoughts") },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    )
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = {
                                    searchOpen = false
                                    vm.query.value = ""
                                }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search") }
                            }
                        )
                    }

                    else -> CenterAlignedTopAppBar(
                        title = { Text("Thoughts", style = MaterialTheme.typography.titleLarge) },
                        actions = {
                            IconButton(onClick = { searchOpen = true }) {
                                Icon(Icons.Default.Search, contentDescription = "Search", tint = SearchTeal)
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More")
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (onlyStarred) "All Thoughts" else "Starred Thoughts") },
                                        onClick = { menuOpen = false; vm.onlyStarred.value = !onlyStarred }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Reminders") },
                                        onClick = { menuOpen = false; onReminders() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (voiceRunning) "Stop voice capture" else "Always listen for wake phrase") },
                                        onClick = { menuOpen = false; toggleVoiceCapture() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Wake phrase…") },
                                        onClick = { menuOpen = false; phraseDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Change PIN") },
                                        onClick = { menuOpen = false; changePin = true }
                                    )
                                    if (canUseFingerprint(context)) DropdownMenuItem(
                                        text = { Text(if (fingerprintOn) "Fingerprint unlock: On" else "Fingerprint unlock: Off") },
                                        onClick = {
                                            menuOpen = false
                                            fingerprintOn = !fingerprintOn
                                            AppLock.setFingerprintEnabled(context, fingerprintOn)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Import Data") },
                                        onClick = { menuOpen = false; importLauncher.launch(arrayOf("*/*")) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Export Data") },
                                        onClick = { menuOpen = false; exportLauncher.launch("thoughts.zip") }
                                    )
                                }
                            }
                        }
                    )
                }
            },
            floatingActionButton = {
                if (selected == null) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (fabExpanded) {
                            FloatingActionButton(
                                onClick = { fabExpanded = false; onAddReminder() },
                                containerColor = Accent,
                                contentColor = Color.White
                            ) { Icon(Icons.Default.Notifications, contentDescription = "Add Reminder") }
                        }
                        FloatingActionButton(
                            onClick = {
                                if (fabExpanded) {
                                    fabExpanded = false
                                    onAdd()
                                } else {
                                    fabExpanded = true
                                }
                            },
                            containerColor = Accent,
                            contentColor = Color.White
                        ) {
                            Icon(
                                if (fabExpanded) Icons.Default.NoteAdd else Icons.Default.Add,
                                contentDescription = "Add Thought"
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                if (thoughts.isEmpty()) {
                    Text(
                        if (query.isNotEmpty()) "No matching thoughts" else "No thoughts yet",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(thoughts, key = { it.id }) { thought ->
                        ThoughtCard(
                            thought = thought,
                            selected = thought.id == selectedId,
                            onClick = {
                                if (selectedId != null) {
                                    selectedId = null
                                } else {
                                    vm.selectedThought.value = thought
                                    onOpen()
                                }
                            },
                            onLongClick = { selectedId = thought.id },
                            onStar = { vm.updateStarred(!thought.starred, thought.id) }
                        )
                    }
                }
                if (fabExpanded) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { fabExpanded = false }
                    )
                }
            }
        }

        // PIN lock: covers everything until unlocked; the first run (no PIN yet) forces setup.
        if (!unlocked) {
            LockScreen(setup = !AppLock.isPinSet(context), onUnlocked = unlock)
        } else if (changePin) {
            LockScreen(setup = true, onUnlocked = { changePin = false }, onCancel = { changePin = false })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThoughtCard(
    thought: Thought,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onStar: () -> Unit
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box {
            Column {
                val text = remember(thought.thought, linkColor) { linkify(thought.thought, linkColor) }
                Text(
                    text,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
                if (!thought.imgSource.isNullOrEmpty()) {
                    AsyncImage(
                        model = ImageStore.file(context, thought.imgSource),
                        contentDescription = "Picked Image",
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(240.dp)
                            .padding(10.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 20.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onStar) {
                        if (thought.starred) {
                            Icon(Icons.Filled.Star, contentDescription = "Unstar", tint = StarYellow)
                        } else {
                            Icon(Icons.Outlined.StarBorder, contentDescription = "Star")
                        }
                    }
                    Text(
                        thought.createdOn.substringBeforeLast(':'),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Box(Modifier.matchParentSize().background(SelectTint))
            }
        }
    }
}
