package maze

import model.Cell
import model.CellState
import model.MazeComplexity
import model.MazeGrid
import kotlin.random.Random

/**
 * Generates mazes using Recursive Backtracking (Depth-First carving).
 *
 * The algorithm carves passages on a grid where every cell starts as a WALL.
 * Cells at even (row, col) positions are "room" cells; odd positions remain walls
 * unless carved through. This guarantees perfect mazes (exactly one path between
 * any two reachable rooms) by construction.
 */
object MazeGenerator {

    /**
     * @param size   The outer dimension of the grid (must be odd for correct carving).
     * @param complexity The desired maze complexity (0, 1, or multiple solutions).
     * @param random Seed-able random for reproducibility in tests.
     */
    fun generate(
        size: Int,
        complexity: MazeComplexity = MazeComplexity.SINGLE_PATH,
        random: Random = Random
    ): MazeGrid {
        // Snap to odd size so carving works correctly
        val dim = if (size % 2 == 0) size + 1 else size

        // Start with everything WALL
        val cells = IntArray(dim * dim) { CellState.WALL.ordinal }

        fun idx(r: Int, c: Int) = r * dim + c
        fun set(r: Int, c: Int, state: CellState) { cells[idx(r, c)] = state.ordinal }

        // ── Recursive DFS carving ─────────────────────────────────────────────
        fun carve(row: Int, col: Int) {
            set(row, col, CellState.OPEN)

            // The four cardinal directions, each stepping 2 cells (room → room)
            val directions = mutableListOf(
                Pair(-2, 0), Pair(2, 0), Pair(0, -2), Pair(0, 2)
            ).also { it.shuffle(random) }

            for ((dr, dc) in directions) {
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until dim && nc in 0 until dim &&
                    cells[idx(nr, nc)] == CellState.WALL.ordinal
                ) {
                    // Knock down the wall between current and neighbour
                    set(row + dr / 2, col + dc / 2, CellState.OPEN)
                    carve(nr, nc)
                }
            }
        }

        // Carve from top-left room cell (1,1)
        carve(1, 1)

        // ── Place start and end ───────────────────────────────────────────────
        val start = Cell(1, 1)
        val end   = Cell(dim - 2, dim - 2)

        set(start.row, start.col, CellState.START)
        set(end.row,   end.col,   CellState.END)

        // ── Handle complexity ────────────────────────────────────────────────
        when (complexity) {
            MazeComplexity.UNSOLVABLE -> {
                sealAroundCell(cells, dim, end)
            }
            MazeComplexity.MULTIPLE_PATHS -> {
                addLoops(cells, dim, random)
            }
            MazeComplexity.SINGLE_PATH -> {
                // Standard perfect maze — no changes needed
            }
        }

        return MazeGrid(
            rows  = dim,
            cols  = dim,
            cells = cells,
            start = start,
            end   = end
        )
    }

    /**
     * Finds walls that separate two open areas and removes a subset of them
     * to create loops (turning the tree into a graph).
     */
    private fun addLoops(cells: IntArray, dim: Int, random: Random) {
        // Scan internal cells (skipping outer boundary)
        for (r in 1 until dim - 1) {
            for (c in 1 until dim - 1) {
                val idx = r * dim + c
                if (cells[idx] == CellState.WALL.ordinal) {
                    // Check if it's a "thin" wall between two OPEN cells
                    val hOpen = cells[idx - 1] == CellState.OPEN.ordinal && 
                               cells[idx + 1] == CellState.OPEN.ordinal
                    val vOpen = cells[idx - dim] == CellState.OPEN.ordinal && 
                               cells[idx + dim] == CellState.OPEN.ordinal
                    
                    // 15% chance to break such a wall
                    if ((hOpen || vOpen) && random.nextFloat() < 0.15f) {
                        cells[idx] = CellState.OPEN.ordinal
                    }
                }
            }
        }
    }

    /**
     * Walls off all open neighbours of [target], making it unreachable.
     */
    private fun sealAroundCell(cells: IntArray, dim: Int, target: Cell) {
        val directions = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in directions) {
            val nr = target.row + dr
            val nc = target.col + dc
            if (nr in 0 until dim && nc in 0 until dim) {
                cells[nr * dim + nc] = CellState.WALL.ordinal
            }
        }
    }
}
