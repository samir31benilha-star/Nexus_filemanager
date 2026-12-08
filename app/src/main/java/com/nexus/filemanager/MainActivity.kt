package com.nexus.filemanager

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile

class MainActivity : ComponentActivity() {
    private var rootUri by mutableStateOf<Uri?>(null)
    private var currentUri by mutableStateOf<Uri?>(null)
    private var entries by mutableStateOf<List<DocumentFile>>(emptyList())
    private var message by mutableStateOf("Choose a folder to start browsing.")

    private val folderPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Some document providers do not grant persistable write access.
                }
                rootUri = uri
                currentUri = uri
                loadFolder(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                NexusFileManagerScreen(
                    entries = entries,
                    message = message,
                    canGoBack = currentUri != null && currentUri != rootUri,
                    onChooseFolder = { folderPicker.launch(null) },
                    onRefresh = { currentUri?.let(::loadFolder) },
                    onBack = { goBack() },
                    onOpen = { file ->
                        if (file.isDirectory) {
                            currentUri = file.uri
                            loadFolder(file.uri)
                        } else {
                            message = "${file.name ?: "File"} · ${formatSize(file.length())}"
                        }
                    }
                )
            }
        }
    }

    private fun loadFolder(uri: Uri) {
        val folder = DocumentFile.fromTreeUri(this, rootUri ?: uri)
            ?.let { root -> findDocument(root, uri) }
            ?: DocumentFile.fromTreeUri(this, uri)
        entries = folder?.listFiles()
            ?.sortedWith(compareBy<DocumentFile>({ !it.isDirectory }, { it.name?.lowercase().orEmpty() }))
            ?.toList().orEmpty()
        message = "${entries.size} items"
    }

    private fun findDocument(root: DocumentFile, target: Uri): DocumentFile? {
        if (root.uri == target) return root
        return try {
            root.findFile(target.lastPathSegment ?: return null)
        } catch (_: Exception) {
            null
        }
    }

    private fun goBack() {
        val uri = currentUri ?: return
        val doc = DocumentFile.fromTreeUri(this, rootUri ?: return) ?: return
        val parent = findParent(doc, uri)
        if (parent != null) {
            currentUri = parent.uri
            loadFolder(parent.uri)
        } else {
            currentUri = rootUri
            rootUri?.let(::loadFolder)
        }
    }

    private fun findParent(root: DocumentFile, target: Uri): DocumentFile? {
        if (root.uri == target) return null
        for (child in root.listFiles()) {
            if (child.uri == target) return root
            if (child.isDirectory) {
                val found = findParent(child, target)
                if (found != null) return found
            }
        }
        return null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NexusFileManagerScreen(
    entries: List<DocumentFile>,
    message: String,
    canGoBack: Boolean,
    onChooseFolder: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
    onOpen: (DocumentFile) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Nexus File Manager", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = canGoBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Storage browser", fontWeight = FontWeight.SemiBold)
                        Text(message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Button(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) {
                Text("Choose storage folder")
            }
            Divider()
            if (entries.isEmpty()) {
                Text("No items to display. Choose a folder or refresh.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(entries, key = { it.uri.toString() }) { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { onOpen(file) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name ?: "Unnamed", fontWeight = FontWeight.Medium)
                                Text(
                                    if (file.isDirectory) "Folder" else formatSize(file.length()),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Divider()
                    }
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes < 0) return "Unknown size"
    if (bytes < 1024) return "$bytes B"
    if (bytes < 1024 * 1024) return "%.1f KB".format(bytes / 1024.0)
    if (bytes < 1024L * 1024L * 1024L) return "%.1f MB".format(bytes / (1024.0 * 1024.0))
    return "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
}
