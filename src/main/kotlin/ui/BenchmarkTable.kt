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

private data class MetricMins(
    val wallTime: Long,
    val calcTime: Long,
    val pathLen: Int,
    val explored: Int,
    val memory: Long,
    val coroutines: Int
)

/**
 * Vertical list of benchmark results, each shown as a large, readable card.
 * Highlights the "best" values in each category across all results.
 */
@Composable
fun BenchmarkComparisonTable(
    results: List<BenchmarkResult>,
    modifier: Modifier = Modifier
) {
    if (results.isEmpty()) return

    val mins = MetricMins(
        wallTime   = results.minOfOrNull { it.totalWallTime } ?: Long.MAX_VALUE,
        calcTime   = results.minOfOrNull { it.calcTimeMs } ?: Long.MAX_VALUE,
        pathLen    = results.filter { it.pathLength > 0 }.minOfOrNull { it.pathLength } ?: Int.MAX_VALUE,
        explored   = results.minOfOrNull { it.cellsExplored } ?: Int.MAX_VALUE,
        memory     = results.minOfOrNull { it.memoryDeltaBytes } ?: Long.MAX_VALUE,
        coroutines = results.minOfOrNull { it.coroutineJobsLaunched } ?: Int.MAX_VALUE
    )

    val winner = results.minByOrNull { it.calcTimeMs }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        results.asReversed().forEach { result ->
            BenchmarkResultCard(
                result = result,
                isWinner = result === winner && results.size > 1,
                mins = mins
            )
        }
    }
}

@Composable
private fun BenchmarkResultCard(
    result: BenchmarkResult,
    isWinner: Boolean,
    mins: MetricMins
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MazeColors.Surface, RoundedCornerShape(10.dp))
            .border(
                width = if (isWinner) 2.dp else 1.dp,
                color = if (isWinner) MazeColors.StatusSolved else MazeColors.Border,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(12.dp)
    ) {
        // ── Header: Algorithm + Status + Winner Badge ────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = result.algorithmName.substringBefore("—").trim(),
                    color = MazeColors.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                if (isWinner) {
                    Text(
                        text = "🏆 OVERALL WINNER",
                        color = MazeColors.StatusSolved,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
            
            val (statusText, statusColor) = when (result.result) {
                is SolveResult.Solved -> "✓ SOLVED" to MazeColors.StatusSolved
                is SolveResult.Unsolvable -> "✗ FAILED" to MazeColors.StatusUnsolvable
                is SolveResult.Cancelled -> "⊘ CANCEL" to MazeColors.StatusCancelled
            }
            
            Text(
                text = statusText,
                color = statusColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(12.dp))

        // ── Metrics Grid ──────────────────────────────────────────────────────
        val metrics = listOf(
            Triple("Wall Time", "${result.totalWallTime}ms", result.totalWallTime == mins.wallTime),
            Triple("Calc Time", "${result.calcTimeMs}ms", result.calcTimeMs == mins.calcTime),
            Triple("Path Len", if (result.pathLength > 0) "${result.pathLength}" else "—", result.pathLength > 0 && result.pathLength == mins.pathLen),
            Triple("Explored", "${result.cellsExplored}", result.cellsExplored == mins.explored),
            Triple("Memory Δ", result.formattedMemory, result.memoryDeltaBytes == mins.memory),
            Triple("Coro Jobs", "${result.coroutineJobsLaunched}", result.coroutineJobsLaunched == mins.coroutines)
        )

        metrics.chunked(2).forEach { rowMetrics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowMetrics.forEach { (label, value, isBest) ->
                    MetricItem(
                        label = label,
                        value = value,
                        isBest = isBest,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    isBest: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            color = MazeColors.TextMuted,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = if (isBest) MazeColors.StatusSolved else MazeColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = if (isBest) FontWeight.ExtraBold else FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        if (isBest) {
            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(2.dp)
                    .background(MazeColors.StatusSolved, RoundedCornerShape(1.dp))
                    .padding(top = 1.dp)
            )
        }
    }
}
