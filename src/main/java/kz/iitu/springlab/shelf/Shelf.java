package kz.iitu.springlab.shelf;

import jakarta.persistence.*;

import java.time.Instant;

/** JPA entity: never leaves the service layer and is never put in the cache (ShelfLayout is). */
@Entity
@Table(name = "shelf")
public class Shelf {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String code;
    private String hall;

    @Column(name = "rows_count")
    private int rows;

    @Column(name = "cols_count")
    private int columns;

    @Column(name = "books_on_shelf")
    private int booksOnShelf;

    @Column(name = "map_version")
    private int mapVersion;

    @Column(name = "map_generated_at")
    private Instant mapGeneratedAt;

    protected Shelf() { }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getHall() { return hall; }
    public int getRows() { return rows; }
    public int getColumns() { return columns; }
    public int getBooksOnShelf() { return booksOnShelf; }
    public int getMapVersion() { return mapVersion; }
    public Instant getMapGeneratedAt() { return mapGeneratedAt; }
    public int getCapacity() { return rows * columns; }

    void apply(ShelfUpdate change) {
        this.hall = change.hall();
        this.booksOnShelf = change.booksOnShelf();
    }

    void mapRegenerated(Instant at) {
        this.mapVersion++;
        this.mapGeneratedAt = at;
    }
}
