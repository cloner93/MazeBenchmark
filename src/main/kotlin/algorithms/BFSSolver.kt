package algorithms

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult
import java.util.LinkedList

/**
 * Breadth-First Search solver.
 *
 * BFS explores all frontier cells at the current distance before advancing,
 * which guarantees the shortest path in an unweighted grid.
 *
 * Visualization strategy:
 *   - The BFS queue represents the "wave front" — shown as HEAD cells.
 *   - Already-dequeued cells that led to the current frontier are VISITED.
 *   - When we reach the end we reconstruct and paint the path in blue.
 */
class BFSSolver : MazeSolver {

    override val name = "BFS — Breadth-First Search"

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult = coroutineScope {

        callbacks.onLog("▶ Parallel BFS starting...")

        val queue = LinkedList<Cell>()
        val cameFrom = mutableMapOf<Cell, Cell>()
        val visited  = mutableSetOf<Cell>()
        val mutex = kotlinx.coroutines.sync.Mutex()

        queue.add(grid.start)
        visited.add(grid.start)

        var currentGrid = grid
        var steps = 0
        var foundPath: List<Cell>? = null

        while (queue.isNotEmpty() && foundPath == null) {
            ensureActive()
            
            // Take all cells currently in queue to process them in parallel (as current frontier level)
            val frontier = mutableListOf<Cell>()
            while(queue.isNotEmpty()) frontier.add(queue.poll())
            
            val jobs = frontier.map { current ->
                launch {
                    callbacks.onCoroutineJobLaunched()
                    
                    if (current == grid.end) {
                        mutex.withLock {
                            if (foundPath == null) {
                                foundPath = reconstructPath(cameFrom, grid.start, grid.end)
                            }
                        }
                        return@launch
                    }

                    val neighbours = grid.openNeighbours(current)
                    for (neighbour in neighbours) {
                        mutex.withLock {
                            if (neighbour !in visited) {
                                visited.add(neighbour)
                                cameFrom[neighbour] = current
                                queue.add(neighbour)
                            }
                        }
                    }
                }
            }
            
            jobs.joinAll()
            steps += frontier.size

            // ── Animation frame ────────────────────────────────────────────
            val pathUpdates = mutableListOf<Pair<Cell, CellState>>()
            mutex.withLock {
                for (v in visited) {
                    if (v !in queue && v != grid.start && v != grid.end) {
                        pathUpdates += v to CellState.VISITED
                    }
                }
                for (q in queue) {
                    if (q != grid.end) pathUpdates += q to CellState.PATH
                }
                for (f in frontier) {
                    if (f != grid.start && f != grid.end) {
                        pathUpdates += f to CellState.HEAD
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
            callbacks.onLog("✅ Parallel BFS solved in $steps steps | Path length: ${finalPath.size}")
            SolveResult.Solved(finalPath)
        } else {
            callbacks.onLog("❌ BFS exhausted all paths — no solution exists")
            SolveResult.Unsolvable
        }
    }
}
