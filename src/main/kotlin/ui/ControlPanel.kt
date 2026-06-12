package ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.AlgorithmType
import model.AppState
import model.BenchmarkResult
import model.SolverStatus
import ui.theme.MazeColors

@Composable
fun ControlPanel(
    state: AppState,
    onNewMaze: () -> Unit,
    onSolve: () -> Unit,
    onAlgorithmSelected: (AlgorithmType) -> Unit,
    onComplexitySelected: (model.MazeComplexity) -> Unit,
    onGeneratorSelected: (model.GeneratorType) -> Unit,
    onTogglePause: () -> Unit,
    onNextStep: () -> Unit,
    onDelayChanged: (Long) -> Unit,
    onSizeChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = modifier
            .background(MazeColors.Surface, RoundedCornerShape(8.dp))
            .border(1.dp, MazeColors.Border, RoundedCornerShape(8.dp))
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        PanelHeader()

        HorizontalDivider(color = MazeColors.Border)

        // ── Status badge ──────────────────────────────────────────────────────
        StatusBadge(status = state.status)

        HorizontalDivider(color = MazeColors.Border)

        // ── Algorithm selection ───────────────────────────────────────────────
        SectionLabel("ALGORITHM")
        AlgorithmSelector(
            selected = state.selectedAlgorithm,
            onSelect = onAlgorithmSelected,
            enabled = state.status != SolverStatus.SOLVING
        )

        HorizontalDivider(color = MazeColors.Border)

        // ── Maze Generator ────────────────────────────────────────────────────
        SectionLabel("GENERATOR")
        GeneratorSelector(
            selected = state.generatorType,
            onSelect = onGeneratorSelected,
            enabled = state.status != SolverStatus.SOLVING
        )

        HorizontalDivider(color = MazeColors.Border)

        // ── Maze Complexity ───────────────────────────────────────────────────
        SectionLabel("MAZE TYPE")
        ComplexitySelector(
            selected = state.mazeComplexity,
            onSelect = onComplexitySelected,
            enabled = state.status != SolverStatus.SOLVING
        )

        HorizontalDivider(color = MazeColors.Border)

        // ── Configuration sliders ─────────────────────────────────────────────
        SectionLabel("STEP DELAY")
        SliderControl(
            label = "${state.stepDelayMs}ms",
            value = state.stepDelayMs.toFloat(),
            range = 0f..150f,
            onValueChange = { onDelayChanged(it.toLong()) },
            enabled = state.status != SolverStatus.SOLVING
        )

        SectionLabel("MAZE SIZE")
        SliderControl(
            label = "${state.mazeSize}×${state.mazeSize}",
            value = state.mazeSize.toFloat(),
            range = 11f..51f,
            steps = 19,
            onValueChange = { onSizeChanged(it.toInt().let { s -> if (s % 2 == 0) s + 1 else s }) },
            enabled = state.status != SolverStatus.SOLVING
        )

        HorizontalDivider(color = MazeColors.Border)

        // ── Action buttons ────────────────────────────────────────────────────
        SectionLabel("ACTIONS")

        AppButton(
            text = "⚡  New Maze",
            color = MazeColors.BtnNeutral,
            hoverColor = MazeColors.BtnNeutralHover,
            onClick = onNewMaze
        )

        val isSolving = state.status == SolverStatus.SOLVING
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppButton(
                text = if (isSolving) "⛔ Stop" else "▶ Solve",
                color = if (isSolving) MazeColors.BtnDanger else MazeColors.BtnPrimary,
                hoverColor = if (isSolving) MazeColors.BtnDangerHover else MazeColors.BtnPrimaryHover,
                onClick = onSolve,
                enabled = state.grid != null,
                modifier = Modifier.weight(1f)
            )
            
            if (isSolving) {
                AppButton(
                    text = if (state.isPaused) "▶" else "⏸",
                    color = MazeColors.BtnNeutral,
                    hoverColor = MazeColors.BtnNeutralHover,
                    onClick = onTogglePause,
                    modifier = Modifier.width(50.dp)
                )
                
                if (state.isPaused) {
                    AppButton(
                        text = "⏭",
                        color = MazeColors.BtnNeutral,
                        hoverColor = MazeColors.BtnNeutralHover,
                        onClick = onNextStep,
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = MazeColors.Border)

        // ── Benchmark summary cards ───────────────────────────────────────────
        if (state.benchmarkResults.isNotEmpty()) {
            SectionLabel("LAST RUN METRICS")
            BenchmarkSummaryCards(state.benchmarkResults.last())
        }

        // ── Export ────────────────────────────────────────────────────────────
        if (state.benchmarkResults.isNotEmpty()) {
            HorizontalDivider(color = MazeColors.Border)
            SectionLabel("DATA EXPORT")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppButton(
                    text = "JSON",
                    color = MazeColors.BtnNeutral,
                    hoverColor = MazeColors.BtnNeutralHover,
                    onClick = { utils.ExportUtils.exportToJson(state.benchmarkResults) },
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    text = "CSV",
                    color = MazeColors.BtnNeutral,
                    hoverColor = MazeColors.BtnNeutralHover,
                    onClick = { utils.ExportUtils.exportToCsv(state.benchmarkResults) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── Footer tip ────────────────────────────────────────────────────────
        Text(
            text = "Run multiple algorithms on the same maze to compare side-by-side.",
            color = MazeColors.TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            lineHeight = 14.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sub-components
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PanelHeader() {
    Column {
        Text(
            text = "MAZE",
            color = MazeColors.Accent,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 4.sp
        )
        Text(
            text = "ALGORITHM BENCHMARKER",
            color = MazeColors.TextSecondary,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 2.sp
        )
    }
}

@Composable
private fun StatusBadge(status: SolverStatus) {
    val (label, color) = when (status) {
        SolverStatus.IDLE        -> "● IDLE"        to MazeColors.StatusIdle
        SolverStatus.SOLVING     -> "◉ SOLVING…"    to MazeColors.StatusSolving
        SolverStatus.SOLVED      -> "✓ SOLVED"      to MazeColors.StatusSolved
        SolverStatus.UNSOLVABLE  -> "✗ UNSOLVABLE"  to MazeColors.StatusUnsolvable
        SolverStatus.CANCELLED   -> "⊘ CANCELLED"   to MazeColors.StatusCancelled
    }

    val animatedColor by animateColorAsState(color, animationSpec = tween(300))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(animatedColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .border(1.dp, animatedColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = animatedColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun AlgorithmSelector(
    selected: AlgorithmType,
    onSelect: (AlgorithmType) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AlgorithmType.entries.forEach { algo ->
            val isSelected = algo == selected
            val interaction = remember { MutableInteractionSource() }
            val isHovered by interaction.collectIsHoveredAsState()

            val bgColor by animateColorAsState(
                when {
                    isSelected -> MazeColors.BtnPrimary.copy(alpha = 0.25f)
                    isHovered && enabled -> MazeColors.SurfaceElevated
                    else -> Color.Transparent
                },
                animationSpec = tween(150)
            )
            val borderColor by animateColorAsState(
                if (isSelected) MazeColors.Accent.copy(alpha = 0.8f)
                else MazeColors.Border,
                animationSpec = tween(150)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                    .hoverable(interaction)
                    .clickable(enabled = enabled) { onSelect(algo) }
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = algo.displayName,
                    color = if (isSelected) MazeColors.Accent else MazeColors.TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.Monospace
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(MazeColors.Accent, RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratorSelector(
    selected: model.GeneratorType,
    onSelect: (model.GeneratorType) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        model.GeneratorType.entries.forEach { gen ->
            val isSelected = gen == selected
            val interaction = remember { MutableInteractionSource() }
            val isHovered by interaction.collectIsHoveredAsState()

            val bgColor by animateColorAsState(
                when {
                    isSelected -> MazeColors.BtnPrimary.copy(alpha = 0.25f)
                    isHovered && enabled -> MazeColors.SurfaceElevated
                    else -> Color.Transparent
                },
                animationSpec = tween(150)
            )
            val borderColor by animateColorAsState(
                if (isSelected) MazeColors.Accent.copy(alpha = 0.8f)
                else MazeColors.Border,
                animationSpec = tween(150)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(bgColor)
                    .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                    .hoverable(interaction)
                    .clickable(enabled = enabled) { onSelect(gen) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when(gen) {
                        model.GeneratorType.DFS -> "DFS (Winding)"
                        model.GeneratorType.PRIMS -> "Prim's (Radial)"
                    },
                    color = if (isSelected) MazeColors.Accent else MazeColors.TextPrimary,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun ComplexitySelector(
    selected: model.MazeComplexity,
    onSelect: (model.MazeComplexity) -> Unit,
    enabled: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            model.MazeComplexity.entries.forEach { complexity ->
                val isSelected = complexity == selected
                val interaction = remember { MutableInteractionSource() }
                val isHovered by interaction.collectIsHoveredAsState()

                val bgColor by animateColorAsState(
                    when {
                        isSelected -> MazeColors.BtnPrimary.copy(alpha = 0.25f)
                        isHovered && enabled -> MazeColors.SurfaceElevated
                        else -> Color.Transparent
                    },
                    animationSpec = tween(150)
                )
                val borderColor by animateColorAsState(
                    if (isSelected) MazeColors.Accent.copy(alpha = 0.8f)
                    else MazeColors.Border,
                    animationSpec = tween(150)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bgColor)
                        .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                        .hoverable(interaction)
                        .clickable(enabled = enabled) { onSelect(complexity) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (complexity) {
                            model.MazeComplexity.SINGLE_PATH -> "1"
                            model.MazeComplexity.MULTIPLE_PATHS -> "N"
                            model.MazeComplexity.UNSOLVABLE -> "0"
                        },
                        color = if (isSelected) MazeColors.Accent else MazeColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Tiny label explaining the symbols
        Text(
            text = "0: No Path | 1: Perfect | N: Multiple",
            color = MazeColors.TextMuted,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun SliderControl(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean,
    steps: Int = 0
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier)
            Text(
                text = label,
                color = MazeColors.Accent,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MazeColors.Accent,
                activeTrackColor = MazeColors.Accent,
                inactiveTrackColor = MazeColors.Border
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AppButton(
    text: String,
    color: Color,
    hoverColor: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()

    val bgColor by animateColorAsState(
        if (isHovered && enabled) hoverColor else color,
        animationSpec = tween(150)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) bgColor else MazeColors.SurfaceElevated)
            .hoverable(interaction)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) MazeColors.TextPrimary else MazeColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun BenchmarkSummaryCards(result: BenchmarkResult) {
    val metrics = listOf(
        "Wall Time"    to "${result.totalWallTime}ms",
        "Calc Time"    to "${result.calcTimeMs}ms",
        "Path Len"     to if (result.pathLength > 0) "${result.pathLength}" else "N/A",
        "Explored"     to "${result.cellsExplored}",
        "Memory Δ"     to result.formattedMemory,
        "Coroutines"   to "${result.coroutineJobsLaunched}"
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        metrics.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                pair.forEach { (label, value) ->
                    MetricCard(label = label, value = value, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(MazeColors.SurfaceElevated, RoundedCornerShape(4.dp))
            .border(1.dp, MazeColors.Border, RoundedCornerShape(4.dp))
            .padding(6.dp)
    ) {
        Text(
            text = label,
            color = MazeColors.TextMuted,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = value,
            color = MazeColors.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = MazeColors.TextMuted,
        fontSize = 9.sp,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 2.sp,
        fontWeight = FontWeight.Medium
    )
}
