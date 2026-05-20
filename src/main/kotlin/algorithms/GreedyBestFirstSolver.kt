package algorithms

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult
import java.util.PriorityQueue
import kotlin.math.abs

/**
 * Greedy Best-First Search solver.
 *
 * Greedy BFS uses f(n) = h(n) where:
 *   h(n) = heuristic estimate from n to goal (Manhattan distance)
 *
 * Unlike A*, it ignores the cost to reach a node (g(n)). This makes it
 * extremely fast as it aggressively pursues the goal, but it is NOT
 * guaranteed to find the shortest path.
 */
class GreedyBestFirstSolver : MazeSolver {

    override val name = "Greedy BFS — Heuristic Only"

    private data class Node(val cell: Cell, val hCost: Int) : Comparable<Node> {
        override fun compareTo(other: Node): Int = this.hCost.compareTo(other.hCost)
    }

    private fun heuristic(a: Cell, b: Cell): Int =
        abs(a.row - b.row) + abs(a.col - b.col)

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult {

        callbacks.onLog("▶ Greedy BFS starting at (${grid.start.row}, ${grid.start.col})")
        
        val openSet   = PriorityQueue<Node>()
        val cameFrom  = mutableMapOf<Cell, Cell>()
        val visited   = mutableSetOf<Cell>()

        openSet.add(Node(grid.start, heuristic(grid.start, grid.end)))
        visited.add(grid.start)

        var currentGrid = grid
        var steps = 0

        while (openSet.isNotEmpty()) {
            scope.ensureActive()

            val current = openSet.poll()
            steps++

            if (current.cell == grid.end) {
                val path = reconstructPath(cameFrom, grid.start, grid.end)
                currentGrid = currentGrid.paintSolution(path)
                callbacks.onGridUpdate(currentGrid)
                callbacks.onLog("✅ Greedy BFS solved in $steps steps | Path length: ${path.size}")
                return SolveResult.Solved(path)
            }

            for (neighbour in grid.openNeighbours(current.cell)) {
                if (neighbour !in visited) {
                    visited.add(neighbour)
                    cameFrom[neighbour] = current.cell
                    openSet.add(Node(neighbour, heuristic(neighbour, grid.end)))
                }
            }

            // ── Animation frame ────────────────────────────────────────────
            val pathUpdates = mutableListOf<Pair<Cell, CellState>>()

            for (v in visited) {
                if (v != grid.start && v != grid.end && openSet.none { it.cell == v }) {
                    pathUpdates += v to CellState.VISITED
                }
            }
            for (node in openSet) {
                if (node.cell != grid.start && node.cell != grid.end) {
                    pathUpdates += node.cell to CellState.PATH
                }
            }
            if (current.cell != grid.start && current.cell != grid.end) {
                pathUpdates += current.cell to CellState.HEAD
            }

            currentGrid = currentGrid.withCells(pathUpdates)
            callbacks.onGridUpdate(currentGrid)

            animationDelay(stepDelayMs, callbacks)
        }

        callbacks.onLog("❌ Greedy BFS failed — no path found")
        return SolveResult.Unsolvable
    }
}
