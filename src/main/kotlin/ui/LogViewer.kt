package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ui.theme.MazeColors

/**
 * LogViewer — auto-scrolling terminal-style log panel.
 *
 * [lines] is collected from the ViewModel's SharedFlow; new lines cause the
 * LazyColumn to scroll to bottom automatically. Line colouring is driven
 * by prefix/content pattern matching.
 */
@Composable
fun LogViewer(
    lines: List<String>,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Auto-scroll to the newest line whenever [lines] grows
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.animateScrollToItem(lines.size - 1)
        }
    }

    Column(
        modifier = modifier
            .background(MazeColors.LogBackground, RoundedCornerShape(8.dp))
            .border(1.dp, MazeColors.Border, RoundedCornerShape(8.dp))
    ) {
        // ── Title bar ─────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MazeColors.Surface, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ALGORITHM LOG",
                    color = MazeColors.TextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${lines.size} lines",
                    color = MazeColors.TextMuted,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Text(
                text = "CLEAR",
                color = MazeColors.Accent,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onClear() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        HorizontalDivider(color = MazeColors.Border, thickness = 1.dp)

        // ── Scrolling log body ────────────────────────────────────────────────
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Use index as the key — guaranteed unique within the list regardless
            // of duplicate line content (indexOf would return the FIRST occurrence
            // for every duplicate, colliding on the same key and crashing).
            itemsIndexed(lines, key = { index, _ -> index }) { _, line ->
                LogLine(line = line)
            }
        }
    }
}

@Composable
private fun LogLine(line: String) {
    Text(
        text = colorize(line),
        fontSize = 11.sp,
        fontFamily = FontFamily.Monospace,
        lineHeight = 16.sp,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * Maps log line content to styled [AnnotatedString] based on prefix/content.
 * This keeps the rendering layer entirely declarative.
 */
private fun colorize(line: String): AnnotatedString = buildAnnotatedString {
    val style = when {
        line.startsWith("✅")                         -> SpanStyle(color = MazeColors.LogText, fontWeight = FontWeight.Bold)
        line.startsWith("❌")                         -> SpanStyle(color = MazeColors.LogTextError, fontWeight = FontWeight.Bold)
        line.startsWith("⛔")                         -> SpanStyle(color = MazeColors.LogTextWarning)
        line.startsWith("▶")                         -> SpanStyle(color = MazeColors.LogTextAccent, fontWeight = FontWeight.Bold)
        line.startsWith("═")  || line.startsWith("━")-> SpanStyle(color = MazeColors.LogTextBench)
        line.startsWith("  BENCHMARK")               -> SpanStyle(color = MazeColors.LogTextBench, fontWeight = FontWeight.Bold)
        line.startsWith("  Result")                   -> SpanStyle(color = MazeColors.LogText, fontWeight = FontWeight.SemiBold)
        line.startsWith("  Path") || line.startsWith("  Cells") -> SpanStyle(color = MazeColors.LogTextAccent)
        line.startsWith("  Wall") || line.startsWith("  Calc")
            || line.startsWith("  Anim")             -> SpanStyle(color = MazeColors.LogTextBench)
        line.startsWith("  Memory") || line.startsWith("  Coroutine") -> SpanStyle(color = MazeColors.LogTextWarning)
        line.startsWith("  ─")                        -> SpanStyle(color = MazeColors.TextMuted)
        line.startsWith("  ")                         -> SpanStyle(color = MazeColors.LogTextDim)
        else                                          -> SpanStyle(color = MazeColors.LogText)
    }

    pushStyle(style)
    append(line)
    pop()
}
