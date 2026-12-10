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

public interface PathFinder {
    /** Both endpoints are open. Include both endpoints; empty means unreachable. */
    List<Cell> path(Maze maze, Cell from, Cell to);
}
