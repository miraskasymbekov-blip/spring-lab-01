package kz.iitu.springlab.shelf;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The DTO that is cached and returned by the controller. Immutable, no lazy associations,
 * Serializable so that the same cache would also work with Redis.
 * grid: one string per row, '#' = a slot with a book, '.' = a free slot.
 */
public record ShelfLayout(long id, String code, String hall, int rows, int columns,
                          int capacity, int booksOnShelf, int freeSlots, int occupancyPercent,
                          int mapVersion, Instant mapGeneratedAt, List<String> grid) implements Serializable {

    static ShelfLayout of(Shelf s) {
        int capacity = s.getCapacity();
        int books = Math.min(s.getBooksOnShelf(), capacity);
        List<String> grid = new ArrayList<>();
        for (int r = 0; r < s.getRows(); r++) {
            StringBuilder row = new StringBuilder();
            for (int c = 0; c < s.getColumns(); c++) {
                row.append(r * s.getColumns() + c < books ? '#' : '.');
            }
            grid.add(row.toString());
        }
        return new ShelfLayout(s.getId(), s.getCode(), s.getHall(), s.getRows(), s.getColumns(),
                capacity, s.getBooksOnShelf(), Math.max(capacity - s.getBooksOnShelf(), 0),
                capacity == 0 ? 0 : s.getBooksOnShelf() * 100 / capacity,
                s.getMapVersion(), s.getMapGeneratedAt(), List.copyOf(grid));
    }
}
