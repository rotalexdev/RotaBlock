package prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.withStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

private val Seed = Color(0xFF0E7C86)
private val Declaration = Color(0xFFC2185B)
private val ObjectBlue = Color(0xFF2F6CA8)
private val ArrayTeal = Color(0xFF2E9D8E)
private val BooleanAmber = Color(0xFFC87F1E)
private val FocusViolet = Color(0xFF7C4DFF)
private val SavedGreen = Color(0xFF2E7D32)
private val Danger = Color(0xFFB3261E)

private val Paper = Color(0xFFF7F3EA)
private val PanelPaper = Color(0xFFFBF8F1)
private val ChromeWhite = Color(0xFFFFFFFF)
private val Ink = Color(0xFF1C1B18)
private val Muted = Color(0xFF6E6A61)
private val Hairline = Color(0xFFE4DECF)

private val PrototypeScheme = lightColorScheme(
    primary = Seed,
    onPrimary = Color.White,
    background = Paper,
    surface = ChromeWhite,
    onSurface = Ink,
    onSurfaceVariant = Muted,
    outline = Hairline,
)

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun AndroidFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        Column(modifier = Modifier.fillMaxSize().background(Paper)) {
            PhoneStatusBar()
            AndroidBar()
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                BlockCanvasMock()
            }
            SelectionSheet()
            GestureBar()
        }
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun DesktopMacFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        DesktopFrame(macControls = true, mode = FrameMode.Blocks)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun DesktopWindowsFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        DesktopFrame(macControls = false, mode = FrameMode.Blocks)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun LinuxFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        DesktopFrame(macControls = false, mode = FrameMode.Blocks)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun DesktopCodeFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        DesktopFrame(macControls = false, mode = FrameMode.Code)
    }
}

@Preview(widthDp = 1280, heightDp = 800)
@Composable
private fun DesktopSplitFramePreview() {
    MaterialTheme(colorScheme = PrototypeScheme) {
        DesktopFrame(macControls = false, mode = FrameMode.Split)
    }
}

private enum class FrameMode { Blocks, Code, Split }

@Composable
private fun DesktopFrame(macControls: Boolean, mode: FrameMode) {
    Column(modifier = Modifier.fillMaxSize().background(Paper)) {
        DesktopTitleBar(macControls)
        ToolbarRow(mode)
        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
            OutlinePane()
            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Hairline))
            when (mode) {
                FrameMode.Blocks -> Box(modifier = Modifier.weight(1f).fillMaxHeight()) { BlockCanvasMock() }
                FrameMode.Code -> Box(modifier = Modifier.weight(1f).fillMaxHeight()) { CodePane() }
                FrameMode.Split -> Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1.15f)) { BlockCanvasMock() }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Hairline))
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) { CodePane() }
                }
            }
        }
        DesktopStatusLine(mode)
    }
}

@Composable
private fun PhoneStatusBar() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 20.dp),
    ) {
        Text("9:41", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Canvas(modifier = Modifier.size(86.dp, 18.dp)) {
            var x = 0f
            listOf(4.dp, 7.dp, 10.dp, 13.dp).forEachIndexed { index, height ->
                val h = height.toPx()
                drawRoundRect(
                    color = Ink.copy(alpha = if (index < 3) 1f else 0.35f),
                    topLeft = Offset(x, size.height - h),
                    size = Size(3.dp.toPx(), h),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                )
                x += 5.dp.toPx()
            }
            val wifiCenter = Offset(x + 11.dp.toPx(), size.height - 2.dp.toPx())
            listOf(12.dp, 8.dp, 4.dp).forEach { radius ->
                val r = radius.toPx()
                drawArc(
                    color = Ink,
                    startAngle = -135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(wifiCenter.x - r, wifiCenter.y - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            drawCircle(color = Ink, radius = 1.8.dp.toPx(), center = wifiCenter)
            val batteryLeft = x + 30.dp.toPx()
            val batteryTop = 3.dp.toPx()
            val batteryWidth = 25.dp.toPx()
            val batteryHeight = 12.dp.toPx()
            drawRoundRect(
                color = Ink.copy(alpha = 0.5f),
                topLeft = Offset(batteryLeft, batteryTop),
                size = Size(batteryWidth, batteryHeight),
                cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawRoundRect(
                color = SavedGreen,
                topLeft = Offset(batteryLeft + 2.dp.toPx(), batteryTop + 2.dp.toPx()),
                size = Size((batteryWidth - 4.dp.toPx()) * 0.78f, batteryHeight - 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
            drawRoundRect(
                color = Ink.copy(alpha = 0.5f),
                topLeft = Offset(batteryLeft + batteryWidth + 1.dp.toPx(), batteryTop + 3.5.dp.toPx()),
                size = Size(2.dp.toPx(), batteryHeight - 7.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

@Composable
private fun AndroidBar() {
    Surface(color = ChromeWhite, shadowElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 4.dp),
        ) {
            Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                Text("document.json", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("Saved · JSON", color = Muted, fontSize = 12.sp)
            }
            IconButton(onClick = {}) {
                Icon(Icons.Filled.FolderOpen, contentDescription = "Open", tint = Muted)
            }
            IconButton(onClick = {}) {
                Icon(Icons.Filled.Save, contentDescription = "Save", tint = Muted)
            }
            IconButton(onClick = {}) {
                Icon(Icons.Filled.Tune, contentDescription = "Selection", tint = Muted)
            }
            IconButton(onClick = {}) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Muted)
            }
        }
    }
}

@Composable
private fun DesktopTitleBar(macControls: Boolean) {
    Surface(color = ChromeWhite, shadowElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(50.dp).padding(horizontal = 12.dp),
        ) {
            if (macControls) {
                TrafficDot(Color(0xFFFF5F57))
                Spacer(Modifier.width(8.dp))
                TrafficDot(Color(0xFFFFBD2E))
                Spacer(Modifier.width(8.dp))
                TrafficDot(Color(0xFF28CA42))
                Spacer(Modifier.width(16.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Seed),
            ) {
                Text("R", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Paper).padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SavedGreen))
                Spacer(Modifier.width(8.dp))
                Text("document.json", color = Ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.width(10.dp))
                Text("×", color = Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SavedGreen))
            Spacer(Modifier.width(6.dp))
            Text("Saved", color = Muted, fontSize = 12.sp)
            if (!macControls) {
                Spacer(Modifier.width(18.dp))
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawLine(
                        color = Ink,
                        start = Offset(1f, size.height / 2),
                        end = Offset(size.width - 1f, size.height / 2),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round,
                    )
                }
                Spacer(Modifier.width(18.dp))
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawRoundRect(
                        color = Ink,
                        topLeft = Offset(2f, 2f),
                        size = Size(size.width - 4f, size.height - 4f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = Stroke(width = 1.8f),
                    )
                }
                Spacer(Modifier.width(18.dp))
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Ink, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun TrafficDot(color: Color) {
    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(color))
}

@Composable
private fun ToolbarRow(mode: FrameMode) {
    Surface(color = ChromeWhite) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 12.dp),
        ) {
            OutlinedButton(onClick = {}) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open", fontSize = 12.sp)
            }
            Spacer(Modifier.width(8.dp))
            Button(onClick = {}) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save", fontSize = 12.sp)
            }
            Spacer(Modifier.width(16.dp))
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(Hairline))
            Spacer(Modifier.width(8.dp))
            UndoRedoGlyph(mirrored = false, tint = Ink)
            Spacer(Modifier.width(10.dp))
            UndoRedoGlyph(mirrored = true, tint = Muted)
            Spacer(Modifier.width(16.dp))
            Row(
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Paper).padding(3.dp),
            ) {
                SegmentChip("Blocks", selected = mode == FrameMode.Blocks)
                SegmentChip("Code", selected = mode == FrameMode.Code)
                SegmentChip("Split", selected = mode == FrameMode.Split)
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = {}) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Insert template", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun UndoRedoGlyph(mirrored: Boolean, tint: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val direction = if (mirrored) -1f else 1f
        val center = Offset(size.width / 2, size.height / 2)
        drawArc(
            color = tint,
            startAngle = if (mirrored) -60f else 240f,
            sweepAngle = if (mirrored) -250f else 250f,
            useCenter = false,
            topLeft = Offset(center.x - 6.dp.toPx(), center.y - 6.dp.toPx()),
            size = Size(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
        )
        val headX = center.x + direction * 6.dp.toPx()
        val headY = center.y - 4.dp.toPx()
        val path = Path()
        path.moveTo(headX, headY)
        path.lineTo(headX - direction * 5.dp.toPx(), headY - 1.dp.toPx())
        path.lineTo(headX - direction * 1.dp.toPx(), headY + 5.dp.toPx())
        path.close()
        drawPath(path, tint)
    }
}

@Composable
private fun SegmentChip(label: String, selected: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Seed else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(label, color = if (selected) Color.White else Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun OutlinePane() {
    Column(
        modifier = Modifier.width(272.dp).fillMaxHeight().background(PanelPaper).padding(horizontal = 14.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Outline", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Paper).padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text("15 blocks", color = Muted, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text("Filter members", color = Muted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        OutlineEntry(depth = 0, glyph = "{}", label = "object", detail = "root", selected = false)
        OutlineGuideRow(depth = 1, glyph = "ab", label = "\"path\"", detail = "string", selected = true)
        OutlineGuideRow(depth = 1, glyph = "#", label = "\"cached\"", detail = "boolean", selected = false)
        OutlineGuideRow(depth = 1, glyph = "{}", label = "\"handler\"", detail = "object", selected = false)
        OutlineGuideRow(depth = 2, glyph = "[]", label = "\"items\"", detail = "array", selected = false)
        Spacer(Modifier.weight(1f))
        Text("Click a row to focus its block", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun OutlineEntry(depth: Int, glyph: String, label: String, detail: String, selected: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) FocusViolet.copy(alpha = 0.14f) else Color.Transparent)
            .padding(start = (depth * 18).dp, top = 7.dp, bottom = 7.dp, end = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(ObjectBlue.copy(alpha = 0.16f)),
        ) {
            Text(glyph, color = ObjectBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(label, color = Ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
        Text(detail, color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun OutlineGuideRow(depth: Int, glyph: String, label: String, detail: String, selected: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Spacer(Modifier.width((depth * 18).dp))
        Box(modifier = Modifier.size(14.dp, 36.dp)) {
            Box(
                modifier = Modifier.align(Alignment.CenterStart).width(14.dp).height(1.dp).background(Hairline),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) FocusViolet.copy(alpha = 0.14f) else Color.Transparent)
                .padding(start = 4.dp, top = 7.dp, bottom = 7.dp, end = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(if (selected) FocusViolet.copy(alpha = 0.2f) else Paper),
                ) {
                    Text(glyph, color = if (selected) FocusViolet else Muted, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(label, color = Ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                Text(detail, color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun SelectionSheet() {
    Surface(color = ChromeWhite, shadowElevation = 6.dp) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally).size(36.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp)).background(Color(0xFFD8D2C2)),
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Selection", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(ObjectBlue).padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text("object", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
            Spacer(Modifier.height(6.dp))
            PropertyRow("Category", "Expression")
            PropertyRow("Value kind", "Object")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TemplateChip("+ member")
                TemplateChip("+ element")
                TemplateChip("+ value")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {}) { Text("Wrap in array", fontSize = 12.sp) }
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(containerColor = Danger.copy(alpha = 0.12f), contentColor = Danger),
                ) { Text("Delete", fontSize = 12.sp) }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun TemplateChip(label: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Paper)
            .border(1.dp, Seed.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(label, color = Seed, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = Ink, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun GestureBar() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(22.dp).background(ChromeWhite),
    ) {
        Box(modifier = Modifier.size(134.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Ink))
    }
}

@Composable
private fun DesktopStatusLine(mode: FrameMode) {
    Surface(color = ChromeWhite, shadowElevation = 2.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 12.dp),
        ) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SavedGreen))
            Spacer(Modifier.width(8.dp))
            Text("Saved · document.json · JSON · UTF-8", color = Muted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(
                when (mode) {
                    FrameMode.Blocks -> "15 blocks · Ln 1, Col 1"
                    FrameMode.Code -> "Ln 2, Col 9 · UTF-8"
                    FrameMode.Split -> "Blocks + Code · Ln 2, Col 9"
                },
                color = Muted,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun BlockCanvasMock() {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 24.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(color = Ink.copy(alpha = 0.07f), radius = 1.3f, center = Offset(x, y))
                    x += step
                }
                y += step
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize().padding(22.dp),
        ) {
            ObjectBlock()
            GhostSlot(label = "member")
            SelectionDock()
        }
    }
}

@Composable
private fun ObjectBlock() {
    BlockSilhouette(color = ObjectBlue, hat = true, mouth = true, modifier = Modifier.width(340.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("{", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            PairBlock(key = "\"path\"", value = "\"/greeting\"", valueKind = "string")
            PairBlock(key = "\"cached\"", value = "true", valueKind = "boolean")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("\"handler\"", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                Spacer(Modifier.width(6.dp))
                Text(":", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.width(6.dp))
                Text("{", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            }
            Box(modifier = Modifier.padding(start = 28.dp)) {
                BlockSilhouette(color = ArrayTeal, hat = false, mouth = false, modifier = Modifier.width(220.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("[", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        Spacer(Modifier.width(8.dp))
                        ValueChip("1", ObjectBlue)
                        Spacer(Modifier.width(6.dp))
                        ValueChip("2", ObjectBlue)
                        Spacer(Modifier.width(8.dp))
                        Text("]", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    }
                }
            }
            Text("}", color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        }
    }
}

@Composable
private fun BlockSilhouette(
    color: Color,
    hat: Boolean,
    mouth: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val corner = 4.dp.toPx()
            val notchLeft = 12.dp.toPx()
            val notchRight = notchLeft + 36.dp.toPx()
            val depth = 8.dp.toPx()
            val mouthLeft = 16.dp.toPx()
            val openBottom = if (mouth) 48.dp.toPx() else 0f
            val mouthFloor = size.height - 48.dp.toPx()
            val path = Path()
            if (hat) {
                val top = 20.dp.toPx()
                path.moveTo(0f, top)
                path.cubicTo(size.width * 0.26f, -6.dp.toPx(), size.width * 0.74f, -6.dp.toPx(), size.width, top)
            } else {
                path.moveTo(0f, depth)
                path.lineTo(notchLeft, depth)
                path.lineTo(notchLeft + 8.dp.toPx(), 0f)
                path.lineTo(notchRight - 8.dp.toPx(), 0f)
                path.lineTo(notchRight, depth)
                path.lineTo(size.width, depth)
            }
            path.lineTo(size.width, size.height - corner)
            path.quadraticBezierTo(size.width, size.height, size.width - corner, size.height)
            path.lineTo(corner, size.height)
            path.quadraticBezierTo(0f, size.height, 0f, size.height - corner)
            path.close()
            drawPath(path, color)
            if (mouth) {
                val cut = Path()
                cut.moveTo(mouthLeft, openBottom)
                cut.lineTo(size.width, openBottom)
                cut.lineTo(size.width, mouthFloor)
                cut.lineTo(mouthLeft, mouthFloor)
                cut.close()
                drawPath(cut, color)
            }
        }
        Box(
            modifier = Modifier.padding(
                start = if (mouth) 28.dp else 16.dp,
                top = if (hat) 28.dp else 20.dp,
                end = 14.dp,
                bottom = 16.dp,
            ),
        ) {
            content()
        }
    }
}

@Composable
private fun PairBlock(key: String, value: String, valueKind: String) {
    Box(modifier = Modifier.padding(start = 6.dp)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val corner = 4.dp.toPx()
            val notchLeft = 12.dp.toPx()
            val notchRight = notchLeft + 36.dp.toPx()
            val depth = 8.dp.toPx()
            val path = Path()
            path.moveTo(0f, depth)
            path.lineTo(notchLeft, depth)
            path.lineTo(notchLeft + 8.dp.toPx(), 0f)
            path.lineTo(notchRight - 8.dp.toPx(), 0f)
            path.lineTo(notchRight, depth)
            path.lineTo(size.width, depth)
            path.lineTo(size.width, size.height - corner)
            path.quadraticBezierTo(size.width, size.height, size.width - corner, size.height)
            path.lineTo(corner, size.height)
            path.quadraticBezierTo(0f, size.height, 0f, size.height - corner)
            path.close()
            drawPath(path, Declaration)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, top = 16.dp, end = 12.dp, bottom = 9.dp),
        ) {
            FieldChip(text = key)
            Spacer(Modifier.width(6.dp))
            Text(":", color = Color.White, fontSize = 13.sp)
            Spacer(Modifier.width(6.dp))
            ValueChipForKind(value, valueKind)
        }
    }
}

@Composable
private fun ValueChipForKind(value: String, valueKind: String) {
    if (valueKind == "boolean") {
        Box(modifier = Modifier.size(74.dp, 30.dp)) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cut = 8.dp.toPx()
                val path = Path()
                path.moveTo(cut, 0f)
                path.lineTo(size.width - cut, 0f)
                path.lineTo(size.width, size.height / 2)
                path.lineTo(size.width - cut, size.height)
                path.lineTo(cut, size.height)
                path.lineTo(0f, size.height / 2)
                path.close()
                drawPath(path, BooleanAmber)
            }
            Box(modifier = Modifier.align(Alignment.Center)) {
                Text(value, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            }
        }
    } else {
        ValueChip(value, ObjectBlue)
    }
}

@Composable
private fun ValueChip(text: String, color: Color) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color).padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

@Composable
private fun FieldChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.94f))
            .border(2.dp, Color(0xFF7C4DFF), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, color = Ink, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

@Composable
private fun SelectionDock() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(ChromeWhite).padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Icon(Icons.Filled.Add, contentDescription = "Insert", tint = Ink, modifier = Modifier.size(16.dp))
        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Danger, modifier = Modifier.size(16.dp))
        Text("object", color = Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun GhostSlot(label: String) {
    Box(modifier = Modifier.size(120.dp, 48.dp)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Color(0xFF9E9E9E),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))),
            )
        }
        Box(modifier = Modifier.align(Alignment.Center)) {
            Text(label, color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun CodePane() {
    val code = highlightedJson()
    Row(modifier = Modifier.fillMaxSize().background(Color(0xFFFCFBF7)).padding(18.dp)) {
        Column(horizontalAlignment = Alignment.End) {
            code.lineCount.forEach { line ->
                Text("$line", color = Muted.copy(alpha = 0.55f), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(3.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Hairline))
        Spacer(Modifier.width(16.dp))
        Column {
            code.lines.forEachIndexed { index, line ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (index == 1) FocusViolet.copy(alpha = 0.13f) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(line, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

private data class CodeLines(val lines: List<androidx.compose.ui.text.AnnotatedString>, val lineCount: List<Int>)

@Composable
private fun highlightedJson(): CodeLines {
    val key = SpanStyle(color = ObjectBlue, fontWeight = FontWeight.SemiBold)
    val string = SpanStyle(color = Color(0xFF137333))
    val number = SpanStyle(color = Color(0xFFB06000))
    val bool = SpanStyle(color = FocusViolet, fontWeight = FontWeight.SemiBold)
    val punct = SpanStyle(color = Muted)
    fun line(vararg parts: Pair<String, SpanStyle>): androidx.compose.ui.text.AnnotatedString =
        buildAnnotatedString {
            parts.forEach { (text, style) -> withStyle(style) { append(text) } }
        }
    val lines = listOf(
        line("{" to punct),
        line("  " to punct, "\"path\"" to key, ": " to punct, "\"/greeting\"" to string, "," to punct),
        line("  " to punct, "\"cached\"" to key, ": " to punct, "true" to bool, "," to punct),
        line("  " to punct, "\"handler\"" to key, ": " to punct, "{" to punct),
        line("    " to punct, "\"status\"" to key, ": " to punct, "200" to number, "," to punct),
        line("    " to punct, "\"items\"" to key, ": " to punct, "[" to punct, "1" to number, ", " to punct, "2" to number, "]" to punct),
        line("  " to punct, "}" to punct),
        line("}" to punct),
    )
    return CodeLines(lines, (1..lines.size).toList())
}
