package kz.iitu.springlab.catalog;

/** Thrown when a book id does not exist; the REST advice turns it into a 404 problem detail. */
public class BookNotFoundException extends RuntimeException {

    private final long id;

    public BookNotFoundException(long id) {
        super("Book " + id + " does not exist");
        this.id = id;
    }

    public long getId() {
        return id;
    }
}
