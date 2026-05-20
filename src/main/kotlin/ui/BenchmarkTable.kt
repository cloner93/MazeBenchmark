package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.BenchmarkResult
import model.SolveResult
import ui.theme.MazeColors

/**
 * Side-by-side comparison table for multiple benchmark runs.
 * Shown in the control panel when more than one result is available.
 */
@Composable
fun BenchmarkComparisonTable(
    results: List<BenchmarkResult>,
    modifier: Modifier = Modifier
) {
    if (results.isEmpty()) return

    Column(
        modifier = modifier
            .background(MazeColors.Surface, RoundedCornerShape(6.dp))
            .border(1.dp, MazeColors.Border, RoundedCornerShape(6.dp))
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        TableHeaderRow(results)

        // ── Data rows ─────────────────────────────────────────────────────────
        val rows = listOf(
            "Outcome"     to { r: BenchmarkResult -> when (r.result) {
                is SolveResult.Solved     -> "✓ Solved"
                is SolveResult.Unsolvable -> "✗ No path"
                is SolveResult.Cancelled  -> "⊘ Cancelled"
            }},
            "Wall time"   to { r: BenchmarkResult -> "${r.totalWallTime}ms" },
            "Calc time"   to { r: BenchmarkResult -> "${r.calcTimeMs}ms" },
            "Anim delay"  to { r: BenchmarkResult -> "${r.animationDelayMs}ms" },
            "Path len"    to { r: BenchmarkResult -> if (r.pathLength > 0) "${r.pathLength}" else "—" },
            "Explored"    to { r: BenchmarkResult -> "${r.cellsExplored}" },
            "Memory Δ"    to { r: BenchmarkResult -> r.formattedMemory },
            "Coroutines"  to { r: BenchmarkResult -> "${r.coroutineJobsLaunched}" }
        )

        rows.forEachIndexed { index, (label, extractor) ->
            TableDataRow(
                label = label,
                values = results.map { extractor(it) },
                shaded = index % 2 == 0
            )
        }
    }
}

@Composable
private fun TableHeaderRow(results: List<BenchmarkResult>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MazeColors.SurfaceElevated, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = "METRIC",
            color = MazeColors.TextMuted,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(64.dp)
        )
        results.forEach { r ->
            val shortName = r.algorithmName.substringBefore("—").trim()
            Text(
                text = shortName,
                color = MazeColors.Accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TableDataRow(
    label: String,
    values: List<String>,
    shaded: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (shaded) MazeColors.SurfaceElevated.copy(alpha = 0.4f) else MazeColors.Surface)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = MazeColors.TextSecondary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.width(64.dp)
        )
        values.forEach { v ->
            Text(
                text = v,
                color = MazeColors.TextPrimary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
