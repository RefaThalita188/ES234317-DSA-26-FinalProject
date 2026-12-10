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

/** Zero-based coordinates. Records provide value equality for sets and maps. */
public record Cell(int row, int col) {
    public Cell offset(int dr, int dc) { return new Cell(row + dr, col + dc); }
}
