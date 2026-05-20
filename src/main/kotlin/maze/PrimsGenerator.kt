package maze

import model.Cell
import model.CellState
import model.MazeComplexity
import model.MazeGrid
import kotlin.random.Random

/**
 * Generates mazes using Randomized Prim's Algorithm.
 */
object PrimsGenerator {

    fun generate(
        size: Int,
        complexity: MazeComplexity = MazeComplexity.SINGLE_PATH,
        random: Random = Random
    ): MazeGrid {
        val dim = if (size % 2 == 0) size + 1 else size
        val cells = IntArray(dim * dim) { CellState.WALL.ordinal }

        fun idx(r: Int, c: Int) = r * dim + c
        
        val start = Cell(1, 1)
        val end = Cell(dim - 2, dim - 2)
        
        cells[idx(start.row, start.col)] = CellState.OPEN.ordinal
        
        val walls = mutableListOf<Pair<Cell, Cell>>() // (wallCell, targetRoom)
        
        fun addFrontiers(r: Int, c: Int) {
            val dirs = listOf(Pair(-2, 0), Pair(2, 0), Pair(0, -2), Pair(0, 2))
            for ((dr, dc) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 1 until dim - 1 && nc in 1 until dim - 1 && cells[idx(nr, nc)] == CellState.WALL.ordinal) {
                    walls.add(Cell(r + dr / 2, c + dc / 2) to Cell(nr, nc))
                }
            }
        }
        
        addFrontiers(start.row, start.col)
        
        while (walls.isNotEmpty()) {
            val (wall, room) = walls.removeAt(random.nextInt(walls.size))
            if (cells[idx(room.row, room.col)] == CellState.WALL.ordinal) {
                cells[idx(wall.row, wall.col)] = CellState.OPEN.ordinal
                cells[idx(room.row, room.col)] = CellState.OPEN.ordinal
                addFrontiers(room.row, room.col)
            }
        }

        cells[idx(start.row, start.col)] = CellState.START.ordinal
        cells[idx(end.row, end.col)] = CellState.END.ordinal

        when (complexity) {
            MazeComplexity.UNSOLVABLE -> MazeUtils.sealAroundCell(cells, dim, end)
            MazeComplexity.MULTIPLE_PATHS -> MazeUtils.addLoops(cells, dim, random)
            MazeComplexity.SINGLE_PATH -> {}
        }

        return MazeGrid(dim, dim, cells, start, end)
    }
}
