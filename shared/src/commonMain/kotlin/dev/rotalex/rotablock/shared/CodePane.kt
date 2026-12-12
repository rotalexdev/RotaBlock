package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The document text as an editing surface, in the reading column the prototypes define: a pinned
 * line-number gutter, a hairline, and a monospace body that scrolls on both axes instead of wrapping.
 *
 * Typing edits a local draft only; nothing reaches the document until Apply commits it through
 * [EditorStore.replaceAllText] as one undoable interaction, and Revert restores the committed text.
 * Leaving the pane discards an unapplied draft.
 *
 * @param store the document store whose committed text is edited.
 * @param bottomInset extra room under the last line so a floating control never covers it.
 */
@Composable
internal fun CodePane(store: EditorStore, bottomInset: Dp = 0.dp, modifier: Modifier = Modifier) {
    var draft by remember(store) { mutableStateOf(TextFieldValue(store.snapshot.text)) }
    LaunchedEffect(store.snapshot.version) {
        if (draft.text != store.snapshot.text) {
            draft = TextFieldValue(store.snapshot.text)
        }
    }
    val dirty = draft.text != store.snapshot.text
    val lines = remember(draft.text) { draft.text.lines() }
    Surface(color = RotaBlockColors.codeSurface, modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Button(
                    onClick = { store.replaceAllText(draft.text) },
                    enabled = dirty,
                ) {
                    Text("Apply")
                }
                OutlinedButton(
                    onClick = { draft = TextFieldValue(store.snapshot.text) },
                    enabled = dirty,
                ) {
                    Text("Revert")
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .padding(start = RULE_X)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(RotaBlockColors.hairline),
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp + bottomInset),
                ) {
                    Column(modifier = Modifier.width(GUTTER_WIDTH)) {
                        for (index in lines.indices) {
                            Text(
                                text = "${index + 1}",
                                color = RotaBlockColors.mutedInk.copy(alpha = 0.55f),
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                    Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        BasicTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            textStyle = TextStyle(
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp),
                        )
                    }
                }
            }
        }
    }
}

private val GUTTER_WIDTH = 30.dp
private val RULE_X = 51.dp

@Preview(widthDp = 411, heightDp = 420)
@Composable
private fun CodePanePreview() {
    RotaBlockTheme {
        val store = remember {
            EditorStore(
                "{\n  \"path\": \"/greeting\",\n  \"cached\": true,\n  \"handler\": {\n    " +
                    "\"status\": 200,\n    \"body\": {\n      \"items\": [1, 2]\n    }\n  }\n}",
            )
        }
        CodePane(store = store)
    }
}
