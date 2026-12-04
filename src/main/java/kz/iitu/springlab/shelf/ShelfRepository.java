package kz.iitu.springlab.shelf;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ShelfRepository extends JpaRepository<Shelf, Long> {

    /** Shelves holding more books than they have slots: what the scheduled audit reports. */
    @Query("select count(s) from Shelf s where s.booksOnShelf > s.rows * s.columns")
    long countOverfull();
}
