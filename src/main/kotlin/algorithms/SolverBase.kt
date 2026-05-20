package algorithms

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult

// ─────────────────────────────────────────────────────────────────────────────
// Callback contract the ViewModel provides to each solver.
// Using suspend callbacks keeps the solver implementations coroutine-aware
// without coupling them to a specific dispatcher or scope.
// ─────────────────────────────────────────────────────────────────────────────
data class SolverCallbacks(
    /** Called once per "animation frame" — replaces the full grid snapshot. */
    val onGridUpdate: suspend (MazeGrid) -> Unit,
    /** Logs a human-readable event line to the log viewer. */
    val onLog: suspend (String) -> Unit,
    /** Increments the coroutine-job counter in benchmarking metrics. */
    val onCoroutineJobLaunched: suspend () -> Unit,
    /** Suspension point for pause/step-by-step logic. */
    val checkPause: suspend () -> Unit
)

// ─────────────────────────────────────────────────────────────────────────────
// Every algorithm implements this interface.
// The solve function runs inside a coroutine — it MUST honour cancellation by
// calling kotlinx.coroutines.ensureActive() or using suspending delay().
// ─────────────────────────────────────────────────────────────────────────────
interface MazeSolver {
    val name: String

    /**
     * Solves [grid] and animates the process via [callbacks].
     * [stepDelayMs] is injected delay between visual frames.
     * [scope] is provided so implementations can launch child coroutines
     * under structured concurrency when needed.
     */
    suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared helpers — extension functions available to all solvers
// ─────────────────────────────────────────────────────────────────────────────

/** Returns the 4-directional open neighbours of [cell] (not WALL, not START). */
fun MazeGrid.openNeighbours(cell: Cell): List<Cell> {
    val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    return dirs.mapNotNull { (dr, dc) ->
        val nr = cell.row + dr
        val nc = cell.col + dc
        if (inBounds(nr, nc) && this[nr, nc] != CellState.WALL) Cell(nr, nc)
        else null
    }
}

/**
 * Paints the current exploration path on the grid.
 * - All cells in [path] become PATH (green).
 * - The last cell in [path] becomes HEAD (red).
 * - [visited] cells not on the path become VISITED (dim white).
 * - START and END cells are preserved.
 */
fun MazeGrid.paintExploration(
    path: List<Cell>,
    visited: Set<Cell>
): MazeGrid {
    val updates = mutableListOf<Pair<Cell, CellState>>()

    for (v in visited) {
        val current = this[v.row, v.col]
        if (current != CellState.START && current != CellState.END && current != CellState.WALL) {
            updates += v to CellState.VISITED
        }
    }
    for (p in path) {
        val current = this[p.row, p.col]
        if (current != CellState.START && current != CellState.END) {
            updates += p to CellState.PATH
        }
    }
    if (path.isNotEmpty()) {
        val head = path.last()
        val current = this[head.row, head.col]
        if (current != CellState.START && current != CellState.END) {
            updates += head to CellState.HEAD
        }
    }
    return withCells(updates)
}

/**
 * Paints the final solution [path] in blue, preserving START/END markers.
 */
fun MazeGrid.paintSolution(path: List<Cell>): MazeGrid {
    val updates = path.mapNotNull { cell ->
        val current = this[cell.row, cell.col]
        if (current != CellState.START && current != CellState.END)
            cell to CellState.SOLUTION
        else null
    }
    return withCells(updates)
}

/**
 * Reconstructs the path from [end] back to [start] using the [cameFrom] map.
 */
fun reconstructPath(cameFrom: Map<Cell, Cell>, start: Cell, end: Cell): List<Cell> {
    val path = mutableListOf<Cell>()
    var current: Cell? = end
    while (current != null && current != start) {
        path.add(current)
        current = cameFrom[current]
    }
    path.add(start)
    path.reverse()
    return path
}

/** Suspend delay wrapper so solvers can be paused between steps. */
suspend fun animationDelay(ms: Long, callbacks: SolverCallbacks) {
    callbacks.checkPause()
    if (ms > 0) kotlinx.coroutines.delay(ms)
}
