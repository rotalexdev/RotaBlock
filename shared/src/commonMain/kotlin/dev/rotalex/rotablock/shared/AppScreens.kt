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
import androidx.compose.material3.FilledButton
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
import androidx.navigation3.runtime.NavKey
import dev.rotalex.rotablock.core.language.LanguageId
import dev.rotalex.rotablock.lang.java.TreeSitterJava
import dev.rotalex.rotablock.lang.json.TreeSitterJson
import dev.rotalex.rotablock.lang.kotlin.TreeSitterKotlin
import dev.rotalex.rotablock.lang.yaml.TreeSitterYaml
import dev.rotalex.rotablock.ui.block.outlineRows
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.writeString
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** Where the app can be: the document library, or one document being edited. */
@Serializable
sealed interface RotaBlockScreen : NavKey {
    /** The library of session documents. */
    @Serializable
    data object Documents : RotaBlockScreen

    /** The editor showing the document with this id. */
    @Serializable
    data class Editor(val documentId: String) : RotaBlockScreen
}

/** One document held by the session: its name, its language, and its last committed text. */
data class SessionDocument(
    val id: String,
    val name: String,
    val language: LanguageId,
    val text: String,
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
    onOpen: (String) -> Unit,
    onNew: (LanguageId) -> Unit,
    onOpenFile: () -> Unit,
    onRemove: (String) -> Unit,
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
            FilledButton(onClick = { onNew(format) }) { Text("New document") }
            OutlinedButton(onClick = onOpenFile) { Text("Open file") }
        }
        Spacer(Modifier.height(20.dp))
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
    onRename: (String) -> Unit,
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
                onRename(file.name)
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
                onSave = {
                    saveLauncher.launch(
                        suggestedName = document.name.substringBeforeLast('.'),
                        defaultExtension = fileExtension(document.language),
                    )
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
        EditorIconAction(label = "Save", onClick = onSave) { tint -> SaveGlyph(tint) }
    }
}
