package algorithms

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult

/**
 * Depth-First Search solver using an explicit stack (iterative, not recursive,
 * to avoid StackOverflowError on large mazes and to support coroutine cancellation).
 *
 * DFS dives deep along one branch, backtracks on dead ends, and is NOT
 * guaranteed to find the shortest path — this contrast with BFS is a key
 * part of the benchmarking value proposition.
 *
 * Visualization:
 *   - The explicit stack represents the current "dive" path — shown as PATH (green).
 *   - The stack's top element is HEAD (red).
 *   - Popped/backtracked cells become VISITED (dim white).
 */
class DFSSolver : MazeSolver {

    override val name = "DFS — Depth-First Search"

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult {

        callbacks.onLog("▶ DFS starting at (${grid.start.row}, ${grid.start.col})")
        callbacks.onLog("  Goal: (${grid.end.row}, ${grid.end.col})")

        // Stack holds the exploration path (parent tracking for reconstruction)
        val stack    = ArrayDeque<Cell>()
        val cameFrom = mutableMapOf<Cell, Cell>()
        val visited  = mutableSetOf<Cell>()

        stack.addLast(grid.start)
        visited.add(grid.start)

        var currentGrid = grid
        var steps = 0

        while (stack.isNotEmpty()) {
            scope.ensureActive()

            val current = stack.last()
            steps++

            if (current == grid.end) {
                val path = reconstructPath(cameFrom, grid.start, grid.end)
                currentGrid = currentGrid.paintSolution(path)
                callbacks.onGridUpdate(currentGrid)
                callbacks.onLog("✅ DFS solved in $steps steps | Path length: ${path.size} (may not be optimal)")
                return SolveResult.Solved(path)
            }

            // Find first unvisited neighbour
            val unvisitedNeighbour = grid.openNeighbours(current).firstOrNull { it !in visited }

            if (unvisitedNeighbour != null) {
                // Dive deeper
                visited.add(unvisitedNeighbour)
                cameFrom[unvisitedNeighbour] = current
                stack.addLast(unvisitedNeighbour)
            } else {
                // Dead end — backtrack
                stack.removeLast()
                if (steps % 10 == 0) {
                    callbacks.onLog("  DFS backtracking at (${ current.row}, ${current.col}) | stack=${stack.size}")
                }
            }

            // ── Animation frame ────────────────────────────────────────────
            val pathUpdates = mutableListOf<Pair<Cell, CellState>>()

            // All visited cells not on the stack → VISITED
            for (v in visited) {
                if (v !in stack && v != grid.start && v != grid.end) {
                    pathUpdates += v to CellState.VISITED
                }
            }
            // Stack contents → PATH
            for (s in stack) {
                if (s != grid.start && s != grid.end) {
                    pathUpdates += s to CellState.PATH
                }
            }
            // Stack top → HEAD
            if (stack.isNotEmpty()) {
                val head = stack.last()
                if (head != grid.start && head != grid.end) {
                    pathUpdates += head to CellState.HEAD
                }
            }

            currentGrid = currentGrid.withCells(pathUpdates)
            callbacks.onGridUpdate(currentGrid)
            animationDelay(stepDelayMs, callbacks)
            }

        callbacks.onLog("❌ DFS exhausted all paths — no solution exists")
        return SolveResult.Unsolvable
    }
}
