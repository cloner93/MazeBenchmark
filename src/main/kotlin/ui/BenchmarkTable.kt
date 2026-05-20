package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.BenchmarkResult
import model.SolveResult
import ui.theme.MazeColors

/**
 * Vertical list of benchmark results, each shown as a compact card.
 * This avoids the horizontal "squeezing" issue when multiple algorithms are compared.
 * Results are displayed in reverse chronological order (newest at the top).
 */
@Composable
fun BenchmarkComparisonTable(
    results: List<BenchmarkResult>,
    modifier: Modifier = Modifier
) {
    if (results.isEmpty()) return

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        results.asReversed().forEach { result ->
            BenchmarkResultCard(result)
        }
    }
}

@Composable
private fun BenchmarkResultCard(result: BenchmarkResult) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MazeColors.Surface, RoundedCornerShape(8.dp))
            .border(1.dp, MazeColors.Border, RoundedCornerShape(8.dp))
            .padding(10.dp)
    ) {
        // Header: Algorithm name + Status icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = result.algorithmName.substringBefore("—").trim(),
                color = MazeColors.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            
            val (statusText, statusColor) = when (result.result) {
                is SolveResult.Solved -> "✓" to MazeColors.StatusSolved
                is SolveResult.Unsolvable -> "✗" to MazeColors.StatusUnsolvable
                is SolveResult.Cancelled -> "⊘" to MazeColors.StatusCancelled
            }
            
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(8.dp))

        // Metrics Grid (2 columns)
        val metrics = listOf(
            "Wall Time" to "${result.totalWallTime}ms",
            "Calc Time" to "${result.calcTimeMs}ms",
            "Path Len"  to if (result.pathLength > 0) "${result.pathLength}" else "—",
            "Explored"  to "${result.cellsExplored}",
            "Memory"    to result.formattedMemory,
            "Coro"      to "${result.coroutineJobsLaunched}"
        )

        metrics.chunked(2).forEach { rowMetrics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowMetrics.forEach { (label, value) ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label.uppercase(),
                            color = MazeColors.TextMuted,
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = value,
                            color = MazeColors.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
