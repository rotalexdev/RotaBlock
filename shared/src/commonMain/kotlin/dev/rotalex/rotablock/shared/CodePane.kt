package dev.rotalex.rotablock.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The document text as the parser reads it, in the reading column the prototypes define: a pinned
 * line-number gutter, a hairline, and a monospace body that scrolls on both axes instead of wrapping.
 *
 * @param text the committed document text.
 * @param bottomInset extra room under the last line so a floating control never covers it.
 */
@Composable
internal fun CodePane(text: String, bottomInset: Dp = 0.dp, modifier: Modifier = Modifier) {
    val lines = remember(text) { text.lines() }
    Surface(color = RotaBlockColors.codeSurface, modifier = modifier) {
        SelectionContainer {
            Box(modifier = Modifier.fillMaxSize()) {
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
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 14.dp),
                    ) {
                        for (line in lines) {
                            Text(
                                text = line,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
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
        CodePane(
            text = "{\n  \"path\": \"/greeting\",\n  \"cached\": true,\n  \"handler\": {\n    " +
                "\"status\": 200,\n    \"body\": {\n      \"items\": [1, 2]\n    }\n  }\n}",
        )
    }
}
