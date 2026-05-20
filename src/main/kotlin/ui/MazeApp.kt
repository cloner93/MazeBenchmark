package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.AppState
import ui.theme.MazeColors
import viewmodel.MazeViewModel

/**
 * MazeApp — root composable.
 *
 * Layout (fixed 3-pane):
 *
 *  ┌─────────────────────────────────────────┐
 *  │  ┌──────────┐  ┌───────────────────────┐│
 *  │  │ Control  │  │   Maze Canvas         ││
 *  │  │  Panel   │  │                       ││
 *  │  │ (240dp)  │  │   (fills remaining)   ││
 *  │  └──────────┘  └───────────────────────┘│
 *  │  ┌──────────────────────────────────────┘
 *  │  │  Log Viewer  (200dp tall)             │
 *  │  └──────────────────────────────────────┘
 *  └─────────────────────────────────────────┘
 *
 * State collection strategy:
 *   - [appState] is collected as Compose State — every emission triggers smart
 *     recomposition only where the state actually changed.
 *   - [logLines] is accumulated in a SnapshotStateList — appending to it causes
 *     only the LogViewer to recompose (not the canvas).
 */
@Composable
fun MazeApp(viewModel: MazeViewModel) {

    val appState by viewModel.appState.collectAsState()

    // Log lines accumulated in a snapshot list — avoids re-collecting the entire list
    val logLines = remember { androidx.compose.runtime.snapshots.SnapshotStateList<String>() }
    LaunchedEffect(Unit) {
        viewModel.logLines.collect { line ->
            logLines.add(line)
            // Cap at 1000 lines to prevent unbounded memory growth
            if (logLines.size > 1000) logLines.removeAt(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MazeColors.Background)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── Top row: Control Panel + Benchmark Table + Maze Canvas ──────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT — Control panel (fixed width)
            ControlPanel(
                state = appState,
                onNewMaze = { viewModel.newMaze() },
                onSolve = { viewModel.solve() },
                onAlgorithmSelected = { viewModel.selectAlgorithm(it) },
                onComplexitySelected = { viewModel.setMazeComplexity(it) },
                onDelayChanged = { viewModel.setStepDelay(it) },
                onSizeChanged = { viewModel.setMazeSize(it) },
                modifier = Modifier
                    .width(230.dp)
                    .fillMaxHeight()
            )

            // MIDDLE — Comparison table (only when data exists)
            if (appState.benchmarkResults.isNotEmpty()) {
                BenchmarkComparisonTable(
                    results = appState.benchmarkResults,
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                )
            }

            // RIGHT — Maze visualization
            MazePanelWithHeader(
                state = appState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        // ── Bottom — Log viewer ───────────────────────────────────────────────
        LogViewer(
            lines = logLines,
            onClear = { logLines.clear() },
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        )
    }
}

@Composable
private fun MazePanelWithHeader(
    state: AppState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Legend strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MazeLegend()
            if (state.selectedAlgorithm == model.AlgorithmType.COMPARE_ALL) {
                Text(
                    text = "CONCURRENT COMPARISON MODE",
                    color = MazeColors.Accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Maze or placeholder
        when {
            state.selectedAlgorithm == model.AlgorithmType.COMPARE_ALL -> {
                ConcurrentMazeGrid(state, Modifier.weight(1f).fillMaxWidth())
            }
            state.grid != null -> {
                MazeCanvas(
                    grid = state.grid,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
            else -> {
                EmptyMazePlaceholder(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ConcurrentMazeGrid(state: AppState, modifier: Modifier = Modifier) {
    val algos = listOf(
        model.AlgorithmType.BFS, model.AlgorithmType.DFS,
        model.AlgorithmType.ASTAR, model.AlgorithmType.DIJKSTRA,
        model.AlgorithmType.GREEDY_BFS, model.AlgorithmType.BIDIRECTIONAL_BFS
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlgorithmCanvas(algos[0], state, Modifier.weight(1f).fillMaxHeight())
            AlgorithmCanvas(algos[1], state, Modifier.weight(1f).fillMaxHeight())
            AlgorithmCanvas(algos[2], state, Modifier.weight(1f).fillMaxHeight())
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AlgorithmCanvas(algos[3], state, Modifier.weight(1f).fillMaxHeight())
            AlgorithmCanvas(algos[4], state, Modifier.weight(1f).fillMaxHeight())
            AlgorithmCanvas(algos[5], state, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun AlgorithmCanvas(type: model.AlgorithmType, state: AppState, modifier: Modifier = Modifier) {
    val grid = state.multiGrids[type] ?: state.grid
    Column(modifier = modifier) {
        Text(
            text = type.displayName.substringBefore(" —"),
            color = MazeColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (grid != null) {
                MazeCanvas(grid = grid, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize().background(MazeColors.Surface))
            }
        }
    }
}

@Composable
private fun EmptyMazePlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(MazeColors.Surface, androidx.compose.foundation.shape.RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "⚡",
                fontSize = 48.sp
            )
            Text(
                text = "Click \"New Maze\" to begin",
                color = MazeColors.TextSecondary,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Then select an algorithm and press Solve",
                color = MazeColors.TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
