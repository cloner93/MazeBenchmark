package ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import model.CellState
import model.MazeGrid
import ui.theme.MazeColors

/**
 * MazeCanvas — draws the full maze grid on a [Canvas] composable.
 *
 * Design decisions:
 * - Uses Canvas (not LazyGrid/Box) for maximum rendering performance.
 *   A 51×51 grid = 2601 cells; Canvas draws them all in a single composable
 *   with no view recycling overhead.
 * - Cell colours are resolved from [CellState] via a pure function — no state
 *   stored inside the drawing layer.
 * - The grid is always square; cell size is derived from the available canvas area.
 */
@Composable
fun MazeCanvas(
    grid: MazeGrid,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(MazeColors.Surface, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width  / grid.cols
            val cellH = size.height / grid.rows
            val cellSize = minOf(cellW, cellH)
            val gap = cellSize * 0.04f         // tiny gap between cells for grid feel

            val offsetX = (size.width  - cellSize * grid.cols) / 2f
            val offsetY = (size.height - cellSize * grid.rows) / 2f

            for (row in 0 until grid.rows) {
                for (col in 0 until grid.cols) {
                    val state = grid[row, col]
                    if (state == CellState.OPEN) continue // Skip background cells
                    
                    val x = offsetX + col * cellSize + gap
                    val y = offsetY + row * cellSize + gap
                    val w = cellSize - gap * 2
                    val h = cellSize - gap * 2

                    drawCell(state, x, y, w, h, cellSize)
                }
            }
        }
    }
}

private fun DrawScope.drawCell(
    state: CellState,
    x: Float, y: Float,
    w: Float, h: Float,
    cellSize: Float
) {
    val radius = CornerRadius(cellSize * 0.12f)

    when (state) {
        CellState.WALL -> {
            drawRoundRect(
                color = MazeColors.CellWall,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
        }

        CellState.OPEN -> {
            drawRoundRect(
                color = MazeColors.CellOpen,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
        }

        CellState.VISITED -> {
            drawRoundRect(
                color = MazeColors.CellOpen,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            // Dim white dot to mark visited
            drawCircle(
                color = MazeColors.CellVisited,
                radius = cellSize * 0.14f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }

        CellState.PATH -> {
            drawRoundRect(
                color = MazeColors.CellPath,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            // Bright centre dot
            drawCircle(
                color = MazeColors.CellPathBright,
                radius = cellSize * 0.18f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }

        CellState.HEAD -> {
            // Outer glow ring
            drawCircle(
                color = MazeColors.CellHeadGlow.copy(alpha = 0.4f),
                radius = cellSize * 0.46f,
                center = Offset(x + w / 2, y + h / 2)
            )
            drawRoundRect(
                color = MazeColors.CellHead,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            // Inner bright core
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = cellSize * 0.14f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }

        CellState.SOLUTION -> {
            // Glow
            drawCircle(
                color = MazeColors.CellSolutionBright.copy(alpha = 0.25f),
                radius = cellSize * 0.46f,
                center = Offset(x + w / 2, y + h / 2)
            )
            drawRoundRect(
                color = MazeColors.CellSolution,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            drawCircle(
                color = MazeColors.CellSolutionBright,
                radius = cellSize * 0.2f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }

        CellState.START -> {
            drawRoundRect(
                color = MazeColors.CellStart,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            // "S" marker drawn as two diagonal lines (simplified cross)
            drawCircle(
                color = Color.White,
                radius = cellSize * 0.22f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }

        CellState.END -> {
            drawRoundRect(
                color = MazeColors.CellEnd,
                topLeft = Offset(x, y), size = Size(w, h),
                cornerRadius = radius
            )
            drawCircle(
                color = Color.White,
                radius = cellSize * 0.22f,
                center = Offset(x + w / 2, y + h / 2)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Legend strip shown above the canvas
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun MazeLegend(modifier: Modifier = Modifier) {
    val items = listOf(
        MazeColors.CellStart    to "Start",
        MazeColors.CellEnd      to "Goal",
        MazeColors.CellWall     to "Wall",
        MazeColors.CellOpen     to "Open",
        MazeColors.CellVisited  to "Visited",
        MazeColors.CellPathBright to "Active Path",
        MazeColors.CellHead     to "Head",
        MazeColors.CellSolutionBright to "Solution"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (color, label) ->
            LegendDot(color = color, label = label)
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(50))
        )
        Text(
            text = label,
            color = MazeColors.TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace
        )
    }
}
