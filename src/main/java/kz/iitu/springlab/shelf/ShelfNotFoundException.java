package kz.iitu.springlab.shelf;

public class ShelfNotFoundException extends RuntimeException {
    public ShelfNotFoundException(long id) {
        super("Shelf " + id + " does not exist");
    }
}
