package algorithms

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult
import java.util.PriorityQueue
import kotlin.math.abs

/**
 * A* (A-Star) Search solver.
 *
 * A* uses f(n) = g(n) + h(n) where:
 *   g(n) = actual cost from start to n (steps taken)
 *   h(n) = heuristic estimate from n to goal (Manhattan distance)
 *
 * With a consistent (admissible) heuristic, A* is guaranteed to find the
 * optimal path — and typically visits far fewer cells than BFS on large mazes.
 *
 * Visualization:
 *   - Open set (priority queue) cells → PATH (green)
 *   - Closed set (fully evaluated) → VISITED (dim white)
 *   - Currently evaluated cell → HEAD (red)
 */
class AStarSolver : MazeSolver {

    override val name = "A* — Heuristic Search"

    private data class Node(
        val cell: Cell,
        val gCost: Int,     // steps from start
        val hCost: Int      // heuristic to goal
    ) : Comparable<Node> {
        val fCost: Int get() = gCost + hCost
        override fun compareTo(other: Node): Int = this.fCost.compareTo(other.fCost)
    }

    /** Manhattan distance heuristic — admissible on a grid with no diagonal moves. */
    private fun heuristic(a: Cell, b: Cell): Int =
        abs(a.row - b.row) + abs(a.col - b.col)

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult = coroutineScope {

        callbacks.onLog("▶ Parallel A* starting...")

        val openSet   = PriorityQueue<Node>()
        val cameFrom  = mutableMapOf<Cell, Cell>()
        val gScore    = mutableMapOf<Cell, Int>().withDefault { Int.MAX_VALUE }
        val closedSet = mutableSetOf<Cell>()
        val mutex     = kotlinx.coroutines.sync.Mutex()

        val startNode = Node(grid.start, 0, heuristic(grid.start, grid.end))
        openSet.add(startNode)
        gScore[grid.start] = 0

        var currentGrid = grid
        var steps = 0
        var foundPath: List<Cell>? = null

        while (openSet.isNotEmpty() && foundPath == null) {
            ensureActive()

            // Process all nodes with the same minimum fCost in parallel
            val batch = mutableListOf<Node>()
            val minF = openSet.peek().fCost
            while (openSet.isNotEmpty() && openSet.peek().fCost == minF) {
                batch.add(openSet.poll())
            }

            val jobs = batch.map { current ->
                launch {
                    callbacks.onCoroutineJobLaunched()
                    
                    val skip = mutex.withLock {
                        if (current.cell in closedSet) true
                        else {
                            closedSet.add(current.cell)
                            false
                        }
                    }
                    if (skip) return@launch

                    if (current.cell == grid.end) {
                        mutex.withLock {
                            if (foundPath == null) {
                                foundPath = reconstructPath(cameFrom, grid.start, grid.end)
                            }
                        }
                        return@launch
                    }

                    for (neighbour in grid.openNeighbours(current.cell)) {
                        val tentativeG = current.gCost + 1
                        mutex.withLock {
                            if (neighbour !in closedSet && tentativeG < gScore.getValue(neighbour)) {
                                cameFrom[neighbour]  = current.cell
                                gScore[neighbour]    = tentativeG
                                val h = heuristic(neighbour, grid.end)
                                openSet.add(Node(neighbour, tentativeG, h))
                            }
                        }
                    }
                }
            }
            
            jobs.joinAll()
            steps += batch.size

            // ── Animation frame ────────────────────────────────────────────
            val pathUpdates = mutableListOf<Pair<Cell, CellState>>()
            mutex.withLock {
                // Closed set → VISITED
                for (c in closedSet) {
                    if (c != grid.start && c != grid.end) {
                        pathUpdates += c to CellState.VISITED
                    }
                }
                // Open set → PATH
                for (node in openSet) {
                    if (node.cell != grid.start && node.cell != grid.end) {
                        pathUpdates += node.cell to CellState.PATH
                    }
                }
                // Batch (current heads) → HEAD
                for (node in batch) {
                    if (node.cell != grid.start && node.cell != grid.end) {
                        pathUpdates += node.cell to CellState.HEAD
                    }
                }
            }

            currentGrid = currentGrid.withCells(pathUpdates)
            callbacks.onGridUpdate(currentGrid)

            if (foundPath != null) break
            animationDelay(stepDelayMs, callbacks)
        }

        val finalPath = foundPath
        if (finalPath != null) {
            currentGrid = currentGrid.paintSolution(finalPath)
            callbacks.onGridUpdate(currentGrid)
            callbacks.onLog("✅ Parallel A* solved in $steps steps | Path length: ${finalPath.size}")
            SolveResult.Solved(finalPath)
        } else {
            callbacks.onLog("❌ A* open set empty — no solution exists")
            SolveResult.Unsolvable
        }
    }
}
