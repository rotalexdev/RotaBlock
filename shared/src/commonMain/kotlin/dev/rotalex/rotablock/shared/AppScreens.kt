package dev.rotalex.rotablock.shared

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.outlineRows
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.launch

/** Where the app can be: the document library, or one document being edited. */
sealed interface RotaBlockScreen {
    /** The library of session documents. */
    data object Documents : RotaBlockScreen

    /** The editor showing the document with this id. */
    data class Editor(val documentId: String) : RotaBlockScreen
}

/** One document held by the session: its name, its language, and its last committed text. */
data class SessionDocument(
    val id: String,
    val name: String,
    val language: LanguageId,
    val text: String,
    val file: PlatformFile? = null,
)

/** The file name a new document in [language] gets without colliding with [taken]. */
internal fun uniqueDocumentName(
    language: LanguageId,
    taken: Set<String>,
    base: String = "Untitled",
): String {
    val extension = fileExtension(language)
    var name = "$base.$extension"
    var counter = 2
    while (name in taken) {
        name = "$base $counter.$extension"
        counter++
    }
    return name
}

/** A named starter document: valid text in [language] that shows nesting, holes and editing. */
data class DocumentPattern(val name: String, val language: LanguageId, val text: String)

/** The patterns the library starts from, one or more per format. */
internal val documentPatterns: List<DocumentPattern> = listOf(
    DocumentPattern(
        "Api response",
        TreeSitterJson.id,
        "{\n  \"status\": 200,\n  \"body\": {\n    \"items\": [1, 2]\n  }\n}\n",
    ),
    DocumentPattern(
        "Settings",
        TreeSitterJson.id,
        "{\n  \"theme\": \"teal\",\n  \"editor\": {\n    \"zoom\": 1.0,\n    \"grid\": true\n  }\n}\n",
    ),
    DocumentPattern(
        "Service config",
        TreeSitterYaml.id,
        "service:\n  name: api\n  replicas: 2\n  tags:\n    - stable\n    - internal\n",
    ),
    DocumentPattern(
        "Point class",
        TreeSitterJava.id,
        "class Point {\n    int x;\n    int y;\n\n    int sum() {\n        return x + y;\n    }\n}\n",
    ),
    DocumentPattern(
        "Greeter",
        TreeSitterKotlin.id,
        "class Greeter(val name: String) {\n    fun greet(): String {\n        return \"Hello, \$name\"\n    }\n}\n\n" +
            "fun main() {\n    val names = listOf(\"Ada\", \"Alan\")\n    names.forEach { println(it) }\n}\n",
    ),
)

internal val documentFormats: List<LanguageId> = listOf(
    TreeSitterJson.id,
    TreeSitterYaml.id,
    TreeSitterJava.id,
    TreeSitterKotlin.id,
)

internal fun formatLabel(language: LanguageId): String = when (language) {
    TreeSitterYaml.id -> "YAML"
    TreeSitterJava.id -> "Java"
    TreeSitterKotlin.id -> "Kotlin"
    else -> "JSON"
}

internal fun fileExtension(language: LanguageId): String = when (language) {
    TreeSitterYaml.id -> "yaml"
    TreeSitterJava.id -> "java"
    TreeSitterKotlin.id -> "kt"
    else -> "json"
}

internal fun starterText(language: LanguageId): String = when (language) {
    TreeSitterYaml.id -> "name: Untitled\n"
    TreeSitterJava.id -> "class Untitled {\n}\n"
    TreeSitterKotlin.id -> "class Untitled\n"
    else -> "{\n}\n"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DocumentsScreen(
    documents: List<SessionDocument>,
    projectName: String?,
    projectFiles: List<PlatformFile>,
    onOpen: (String) -> Unit,
    onNew: (LanguageId) -> Unit,
    onOpenFile: () -> Unit,
    onRemove: (String) -> Unit,
    onOpenProject: () -> Unit,
    onCloseProject: () -> Unit,
    onOpenProjectFile: (PlatformFile) -> Unit,
    onNewPattern: (DocumentPattern) -> Unit,
) {
    var format by remember { mutableStateOf(TreeSitterJson.id) }
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = "RotaBlock",
            style = MaterialTheme.typography.headlineLarge,
            color = RotaBlockColors.strongInk,
        )
        Text(
            text = "Block editor for JSON, YAML, Java and Kotlin",
            style = MaterialTheme.typography.bodyMedium,
            color = RotaBlockColors.mutedInk,
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "New document",
            style = MaterialTheme.typography.titleMedium,
            color = RotaBlockColors.strongInk,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            documentFormats.forEach { language ->
                FilterChip(
                    selected = format == language,
                    onClick = { format = language },
                    label = { Text(formatLabel(language)) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onNew(format) }) { Text("New document") }
            OutlinedButton(onClick = onOpenFile) { Text("Open file") }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Start from a pattern",
            style = MaterialTheme.typography.titleMedium,
            color = RotaBlockColors.strongInk,
        )
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            documentPatterns.forEach { pattern ->
                Surface(
                    color = RotaBlockColors.outlineSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNewPattern(pattern) },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = pattern.name,
                            color = RotaBlockColors.strongInk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = formatLabel(pattern.language),
                            color = RotaBlockColors.mutedInk,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (projectName != null) "Project · $projectName" else "Project",
                style = MaterialTheme.typography.titleMedium,
                color = RotaBlockColors.strongInk,
                modifier = Modifier.weight(1f),
            )
            if (projectName != null) {
                TextButton(onClick = onCloseProject) { Text("Close project") }
            } else {
                TextButton(onClick = onOpenProject) { Text("Open project") }
            }
        }
        if (projectName != null) {
            if (projectFiles.isEmpty()) {
                Text(
                    text = "No supported documents in this folder yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RotaBlockColors.mutedInk,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    projectFiles.forEach { file ->
                        Surface(
                            color = RotaBlockColors.outlineSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenProjectFile(file) },
                        ) {
                            Text(
                                text = file.name,
                                color = RotaBlockColors.strongInk,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text = "Documents",
            style = MaterialTheme.typography.titleMedium,
            color = RotaBlockColors.strongInk,
        )
        Spacer(Modifier.height(8.dp))
        if (documents.isEmpty()) {
            Text(
                text = "No documents yet. Create one or open a file.",
                style = MaterialTheme.typography.bodyMedium,
                color = RotaBlockColors.mutedInk,
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(documents, key = { document -> document.id }) { document ->
                    Surface(
                        color = RotaBlockColors.outlineSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(document.id) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = document.name,
                                    color = RotaBlockColors.strongInk,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${formatLabel(document.language)} · ${document.text.length} characters",
                                    color = RotaBlockColors.mutedInk,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(onClick = { onRemove(document.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DocumentEditorScreen(
    document: SessionDocument,
    onBack: () -> Unit,
    onPersist: (String) -> Unit,
    onSavedFile: (PlatformFile) -> Unit,
) {
    val store = remember(document.id) { EditorStore(document.text, language = document.language) }
    DisposableEffect(store) {
        onDispose { onPersist(store.snapshot.text) }
    }
    val scope = rememberCoroutineScope()
    val saveLauncher = rememberFileSaverLauncher(FileKitDialogSettings.createDefault()) { file ->
        if (file != null) {
            scope.launch {
                file.writeString(store.snapshot.text)
                onSavedFile(file)
            }
        }
    }
    val blockCount = remember(store.snapshot.tree) {
        outlineRows(store.snapshot.tree.root).sumOf { row -> row.descendantCount }
    }
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            DocumentToolbar(
                name = document.name,
                detail = "${formatLabel(document.language)} · $blockCount blocks",
                onBack = onBack,
                onUndo = { store.undo() },
                onRedo = { store.redo() },
                onSave = {
                    val backing = document.file
                    if (backing != null) {
                        scope.launch {
                            backing.writeString(store.snapshot.text)
                            onSavedFile(backing)
                        }
                    } else {
                        saveLauncher.launch(
                            suggestedName = document.name.substringBeforeLast('.'),
                            defaultExtension = fileExtension(document.language),
                        )
                    }
                },
            )
            AdaptiveWorkspace(
                store = store,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@Composable
private fun DocumentToolbar(
    name: String,
    detail: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(54.dp).padding(start = 6.dp, end = 10.dp),
    ) {
        EditorIconAction(label = "Back", onClick = onBack) { tint -> BackGlyph(tint) }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                color = RotaBlockColors.strongInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                color = RotaBlockColors.mutedInk,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        EditorIconAction(label = "Undo", onClick = onUndo) { tint -> UndoGlyph(tint) }
        EditorIconAction(label = "Redo", onClick = onRedo) { tint -> RedoGlyph(tint) }
        EditorIconAction(label = "Save", onClick = onSave) { tint -> SaveGlyph(tint) }
    }
}
