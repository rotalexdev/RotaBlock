package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.draw.clip
import dev.rotalex.rotablock.core.block.SlotCategory
import dev.rotalex.rotablock.core.block.ValueKind
import dev.rotalex.rotablock.ui.block.BlockPalette
import dev.rotalex.rotablock.ui.block.CanvasBackground
import dev.rotalex.rotablock.ui.block.outlineRows
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitDialogSettings
import io.github.vinceglb.filekit.dialogs.compose.rememberFileSaverLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.writeBytes
import io.github.vinceglb.filekit.writeString
import dev.rotalex.rotablock.shared.apptemplate.TemplateFile
import dev.rotalex.rotablock.shared.apptemplate.androidComposeProject
import dev.rotalex.rotablock.shared.apptemplate.zipProject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Where the app can be: the document library, or one document being edited. */
sealed interface RotaBlockScreen {
    /** The library of session documents. */
    data object Documents : RotaBlockScreen

    /** The folder of documents on disk that the session works against. */
    data object Projects : RotaBlockScreen

    /** The application settings. */
    data object Settings : RotaBlockScreen

    /** What the application is and the formats it edits. */
    data object About : RotaBlockScreen

    /** The editor showing the document with this id. */
    data class Editor(val documentId: String) : RotaBlockScreen
}

/** Makes [tab] the back stack root, dropping every screen pushed above it. */
internal fun selectTab(backStack: MutableList<RotaBlockScreen>, tab: RotaBlockScreen) {
    while (backStack.size > 1) backStack.removeLastOrNull()
    if (backStack.isEmpty()) backStack.add(tab) else backStack[0] = tab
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
    onOpen: (String) -> Unit,
    onNew: (LanguageId) -> Unit,
    onOpenFile: () -> Unit,
    onRemove: (String) -> Unit,
    onNewPattern: (DocumentPattern) -> Unit,
    onSelectTab: (RotaBlockScreen) -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    var format by remember { mutableStateOf(TreeSitterJson.id) }
    Scaffold(
        topBar = {
            AppTopBar(
                title = "RotaBlock",
                subtitle = "Block editor for JSON, YAML, Java and Kotlin",
                onSettings = onSettings,
                onAbout = onAbout,
            )
        },
        bottomBar = { AppNavigationBar(RotaBlockScreen.Documents, onSelectTab) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 20.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Your documents",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (documents.size == 1) {
                            "1 document in this session"
                        } else {
                            "${documents.size} documents in this session"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "New document",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Pick a format and start from a blank page.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            documentFormats.forEach { language ->
                                FilterChip(
                                    selected = format == language,
                                    onClick = { format = language },
                                    label = { Text(formatLabel(language)) },
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { onNew(format) }) { Text("New document") }
                            OutlinedButton(onClick = onOpenFile) { Text("Open file") }
                        }
                    }
                }
            }
            item { SectionTitle("Start from a pattern") }
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    documentPatterns.forEach { pattern ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.width(168.dp).clickable { onNewPattern(pattern) },
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                FormatBadge(pattern.language)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = pattern.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formatLabel(pattern.language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            item { SectionTitle("Documents") }
            if (documents.isEmpty()) {
                item {
                    Text(
                        text = "No documents yet. Create one above or open a file.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(documents, key = { document -> document.id }) { document ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(document.id) },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            FormatBadge(document.language)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = document.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${formatLabel(document.language)} · ${document.text.length} characters",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onRemove(document.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove ${document.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun FormatBadge(language: LanguageId) {
    val palette = remember { BlockPalette() }
    val (category, valueKind) = when (language) {
        TreeSitterJson.id -> SlotCategory.EXPRESSION to ValueKind.OBJECT
        TreeSitterYaml.id -> SlotCategory.STATEMENT to ValueKind.ARRAY
        TreeSitterJava.id -> SlotCategory.DECLARATION to ValueKind.UNKNOWN
        else -> SlotCategory.TYPE to ValueKind.BOOLEAN
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.fill(category, valueKind)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formatLabel(language).take(2).uppercase(),
            color = palette.onBlock,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                subtitle?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            OverflowMenu(onSettings = onSettings, onAbout = onAbout)
        },
    )
}

@Composable
private fun OverflowMenu(onSettings: () -> Unit, onAbout: () -> Unit, onExportProject: (() -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Settings") },
                leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                onClick = {
                    open = false
                    onSettings()
                },
            )
            if (onExportProject != null) {
                DropdownMenuItem(
                    text = { Text("Export project") },
                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                    onClick = {
                        open = false
                        onExportProject()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text("About") },
                leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                onClick = {
                    open = false
                    onAbout()
                },
            )
        }
    }
}

@Composable
internal fun AppNavigationBar(current: RotaBlockScreen, onSelectTab: (RotaBlockScreen) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = current == RotaBlockScreen.Documents,
            onClick = { onSelectTab(RotaBlockScreen.Documents) },
            icon = { Icon(Icons.Filled.Description, contentDescription = "Documents") },
            label = { Text("Documents") },
        )
        NavigationBarItem(
            selected = current == RotaBlockScreen.Projects,
            onClick = { onSelectTab(RotaBlockScreen.Projects) },
            icon = { Icon(Icons.Filled.FolderOpen, contentDescription = "Projects") },
            label = { Text("Projects") },
        )
    }
}

@Composable
internal fun ProjectsScreen(
    projectName: String?,
    projectFiles: List<PlatformFile>,
    onOpenProject: () -> Unit,
    onCloseProject: () -> Unit,
    onOpenProjectFile: (PlatformFile) -> Unit,
    onSelectTab: (RotaBlockScreen) -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppTopBar(
                title = "Projects",
                subtitle = projectName?.let { name -> "Folder · $name" },
                onSettings = onSettings,
                onAbout = onAbout,
            )
        },
        bottomBar = { AppNavigationBar(RotaBlockScreen.Projects, onSelectTab) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 20.dp),
        ) {
            item {
                Column {
                    Text(
                        text = projectName ?: "No project open",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (projectName == null) {
                            "Open a folder to work against the files on disk"
                        } else if (projectFiles.size == 1) {
                            "1 document in this folder"
                        } else {
                            "${projectFiles.size} documents in this folder"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (projectName == null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Icon(
                                Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Work from a folder",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Its documents are listed here, created inside it, and saved in place.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = onOpenProject) { Text("Open project") }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = projectName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Project folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = onCloseProject) { Text("Close") }
                        }
                    }
                }
                if (projectFiles.isEmpty()) {
                    item {
                        Text(
                            text = "No supported documents in this folder yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(projectFiles, key = { file -> file.path }) { file ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenProjectFile(file) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp),
                            ) {
                                FormatBadge(languageForFileName(file.name))
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    canvasBackground: CanvasBackground,
    onCanvasBackground: (CanvasBackground) -> Unit,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppTopBar(title = "Settings", onBack = onBack, onSettings = onSettings, onAbout = onAbout)
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "Theme",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose how RotaBlock colors itself.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            ThemeMode.entries.forEach { mode ->
                SettingChoiceRow(
                    title = themeModeLabel(mode),
                    description = themeModeDescription(mode),
                    selected = themeMode == mode,
                    onClick = { onThemeMode(mode) },
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Canvas background",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "The guide pattern behind the blocks while editing.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            CanvasBackground.entries.forEach { background ->
                SettingChoiceRow(
                    title = canvasBackgroundLabel(background),
                    description = canvasBackgroundDescription(background),
                    selected = canvasBackground == background,
                    onClick = { onCanvasBackground(background) },
                )
            }
        }
    }
}

@Composable
private fun SettingChoiceRow(title: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 6.dp),
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun canvasBackgroundLabel(background: CanvasBackground): String = when (background) {
    CanvasBackground.None -> "None"
    CanvasBackground.Dots -> "Dots"
    CanvasBackground.Lines -> "Lines"
}

internal fun canvasBackgroundDescription(background: CanvasBackground): String = when (background) {
    CanvasBackground.None -> "Plain canvas"
    CanvasBackground.Dots -> "Dot grid behind the blocks"
    CanvasBackground.Lines -> "Ruled lines behind the blocks"
}

internal fun themeModeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.System -> "System"
    ThemeMode.Light -> "Light"
    ThemeMode.Dark -> "Dark"
}

internal fun themeModeDescription(mode: ThemeMode): String = when (mode) {
    ThemeMode.System -> "Follow the device setting"
    ThemeMode.Light -> "Always light"
    ThemeMode.Dark -> "Always dark"
}

@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    Scaffold(
        topBar = {
            AppTopBar(title = "About", onBack = onBack, onSettings = onSettings, onAbout = onAbout)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                text = "RotaBlock",
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "A block editor for JSON, YAML, Java and Kotlin.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Text is the source of truth: blocks are a live projection of the document, " +
                    "and every block edit compiles back into a minimal text edit.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Formats",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            documentFormats.forEach { language ->
                ListItem(
                    headlineContent = { Text(formatLabel(language)) },
                    supportingContent = { Text(fileExtension(language)) },
                )
            }
        }
    }
}

@Composable
internal fun DocumentEditorScreen(
    document: SessionDocument,
    canvasBackground: CanvasBackground,
    onBack: () -> Unit,
    onPersist: (String) -> Unit,
    onSavedFile: (PlatformFile) -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val store = remember(document.id) { EditorStore(document.text, language = document.language) }
    val scratchDataStore = rememberScratchDataStore()
    val scratchStore = remember(scratchDataStore) { ScratchStore(scratchDataStore) }
    val laneKey = document.file?.path ?: document.id
    var laneSeeded by remember(document.id) { mutableStateOf(false) }
    LaunchedEffect(document.id, laneKey) {
        store.restoreScratch(scratchStore.lane(laneKey).first())
        laneSeeded = true
    }
    LaunchedEffect(store, laneKey) {
        snapshotFlow { store.parkedEntries }.collect { entries ->
            if (laneSeeded) {
                scratchStore.save(laneKey, entries)
            }
        }
    }
    DisposableEffect(store) {
        onDispose { onPersist(store.snapshot.text) }
    }
    val scope = rememberCoroutineScope()
    val exportProjectLauncher = rememberFileSaverLauncher(FileKitDialogSettings.createDefault()) { file ->
        if (file != null) {
            scope.launch {
                val files = androidComposeProject(
                    appName = document.name.substringBeforeLast('.'),
                    applicationId = "com.example.app",
                ).map { template ->
                    if (template.path.endsWith("MainActivity.kt")) {
                        TemplateFile(template.path, store.snapshot.text)
                    } else {
                        template
                    }
                }
                file.writeBytes(zipProject(files))
            }
        }
    }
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
        Column(modifier = Modifier.fillMaxSize()) {
            DocumentToolbar(
                name = document.name,
                detail = "${formatLabel(document.language)} · $blockCount blocks",
                onBack = onBack,
                onSettings = onSettings,
                onAbout = onAbout,
                onExportProject = if (document.language == TreeSitterKotlin.id) {
                    { exportProjectLauncher.launch(suggestedName = "app", defaultExtension = "zip") }
                } else {
                    null
                },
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
                canvasBackground = canvasBackground,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DocumentToolbar(
    name: String,
    detail: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onExportProject: (() -> Unit)? = null,
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        actions = {
            IconButton(onClick = onUndo) {
                Icon(Icons.Filled.Undo, contentDescription = "Undo")
            }
            IconButton(onClick = onRedo) {
                Icon(Icons.Filled.Redo, contentDescription = "Redo")
            }
            IconButton(onClick = onSave) {
                Icon(Icons.Filled.Save, contentDescription = "Save")
            }
            OverflowMenu(onSettings = onSettings, onAbout = onAbout, onExportProject = onExportProject)
        },
    )
}
