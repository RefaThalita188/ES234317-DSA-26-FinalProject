/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #14
 * 1 - 5026251180 - Naila Izzati Belladiva (naaichandesu)
 * 2 - 5026251188 - Refa Thalita Ardila (RefaThalita188)
 * 3 - 5026251206 - Ghania Parsa Rasheeda Ramadhani Wachid (ghaniaparsa)
*/ 
package maze;

import java.util.List;

public final class GameState {
    private final Maze maze;
    private final PathFinder finder;
    private Cell player;
    private int moves;

    public GameState(Maze maze, PathFinder finder) {
        this.maze = maze;
        this.finder = finder;
        reset();
    }

    public Maze maze() { return maze; }
    public Cell player() { return player; }
    public int moves() { return moves; }
    public boolean won() { return player.equals(maze.exit()); }

    public void reset() {
        player = maze.start();
        moves = 0;
    }

    /** Return true only when the move is applied. */
   public boolean move(int dr, int dc) {
        if (won()) {
            return false;
        }
        Cell target = player.offset(dr, dc);
        if (!maze.neighbours(player).contains(target)) {
            return false;
        }
        player = target;
        moves++;
        return true;
    }

    public List<Cell> route() { return finder.path(maze, player, maze.exit()); }
}
