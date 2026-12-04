package kz.iitu.springlab.shelf;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

/** What a librarian may change on a shelf. */
public record ShelfUpdate(@NotBlank String hall, @PositiveOrZero int booksOnShelf) { }
