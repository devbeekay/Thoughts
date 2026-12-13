package com.beekay.thoughts.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.beekay.thoughts.util.ImageStore
import com.beekay.thoughts.util.linkify
import com.beekay.thoughts.viewmodel.ThoughtViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DescribeThoughtScreen(vm: ThoughtViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val thought by vm.selectedThought.collectAsStateWithLifecycle()
    val linkColor = MaterialTheme.colorScheme.primary

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Thought") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val t = thought
        if (t != null) {
            Column(
                Modifier
                    .padding(padding)
                    .padding(horizontal = 18.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                val text = remember(t.thought, linkColor) { linkify(t.thought, linkColor, phones = true) }
                SelectionContainer {
                    Text(text, fontSize = 14.sp)
                }
                if (!t.imgSource.isNullOrEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    AsyncImage(
                        model = ImageStore.file(context, t.imgSource),
                        contentDescription = "Picked Image",
                        modifier = Modifier.fillMaxWidth(),
                        contentScale = ContentScale.FillWidth
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
