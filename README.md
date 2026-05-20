# 🧩 MazeBenchmark

**A Professional-Grade Maze Solving Algorithm Visualizer & Benchmarking Suite.**

Built with **Kotlin** and **Compose Desktop**, MazeBenchmark is a tool designed to analyze, visualize, and compare the performance of various pathfinding algorithms in real-time. It provides deep insights into computational efficiency, memory allocation, and algorithmic behavior.

---

## 🚀 Key Features

### 🔍 Pathfinding Algorithms
- **A* Search:** Intelligent heuristic-based pathfinding using Manhattan distance.
- **Dijkstra’s Algorithm:** Guaranteed shortest path with uniform cost.
- **BFS (Breadth-First Search):** Exploration-focused shortest path search.
- **DFS (Depth-First Search):** Memory-efficient winding search.
- **Bidirectional BFS:** Dual-frontier search for faster convergence.
- **Greedy Best-First Search:** Heuristic-only prioritized search.

### 🏗️ Maze Generation
- **Recursive Backtracking (DFS):** Generates dense, winding "perfect" mazes.
- **Randomized Prim's Algorithm:** Creates radial, branching maze structures.
- **Configurable Complexity:** Choose between **Single Solution**, **Multiple Paths (Braid)**, or **Unsolvable** mazes.

### 📊 Professional Benchmarking
- **Thread-Level Memory Tracking:** Uses `ThreadMXBean` for precise allocation measurement per algorithm run.
- **Performance Highlighting:** Automatically identifies and highlights the best performing algorithm across all metrics.
- **Winner Detection:** 🏆 Real-time identification of the "Overall Winner" based on calculation speed.
- **Comprehensive Metrics:** Tracks Wall Time, Pure Calc Time, Memory Delta, Cells Explored, and Coroutine Job overhead.

### 🛠️ Advanced UX & Tools
- **Step-by-Step Mode:** Pause and manually step through algorithm frames for debugging and analysis.
- **Data Export:** Save your benchmarking results as **JSON** or **CSV** for external analysis.
- **Responsive UI:** Fully adaptive layout that scales from small windows to 4K displays.
- **Concurrent Comparison:** Run all algorithms simultaneously on the same grid to see them compete in real-time.

---

## 🛠️ Tech Stack

- **Language:** [Kotlin](https://kotlinlang.org/)
- **UI Framework:** [Compose Multiplatform (Desktop)](https://www.jetbrains.com/lp/compose-mpp/)
- **Concurrency:** [Kotlinx Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- **Dependency Injection:** [Koin](https://insert-koin.io/)
- **Serialization:** [Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization)
- **Build System:** Gradle (Kotlin DSL)

---

## 📥 Installation & Running

### Prerequisites
- JDK 17 or higher.

### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/yourusername/MazeBenchmark.git
   cd MazeBenchmark
   ```
2. Run the application:
   ```bash
   ./gradlew run
   ```
3. Run tests:
   ```bash
   ./gradlew test
   ```

---

## 🧪 Testing

The project includes a suite of unit tests to ensure algorithmic correctness and reliability.
- **Solvability Verification:** Ensures that algorithms find valid paths in complex grids.
- **Heuristic Integrity:** Validates that A* and other informed searches behave as expected.

---

## 📜 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

*Built with ❤️ by [Your Name]*
