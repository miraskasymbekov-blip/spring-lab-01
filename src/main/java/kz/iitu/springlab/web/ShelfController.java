package kz.iitu.springlab.web;

import jakarta.validation.Valid;
import kz.iitu.springlab.shelf.ShelfLayout;
import kz.iitu.springlab.shelf.ShelfMapService;
import kz.iitu.springlab.shelf.ShelfNotFoundException;
import kz.iitu.springlab.shelf.ShelfService;
import kz.iitu.springlab.shelf.ShelfUpdate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** Lab 13, variant 11: the shelf layout (cached read), its write paths, and the async map regeneration. */
@RestController
@RequestMapping("/api/shelves")
public class ShelfController {

    private static final Logger log = LoggerFactory.getLogger(ShelfController.class);

    private final ShelfService shelves;
    private final ShelfMapService maps;

    public ShelfController(ShelfService shelves, ShelfMapService maps) {
        this.shelves = shelves;
        this.maps = maps;
    }

    @GetMapping("/{id}/layout")
    public ShelfLayout layout(@PathVariable long id) {
        log.info("GET layout of shelf {}", id);          // on a cache hit no SQL follows this line
        ShelfLayout layout = shelves.layout(id);
        if (layout == null) {
            throw new ShelfNotFoundException(id);
        }
        return layout;
    }

    @PutMapping("/{id}")
    public ShelfLayout update(@PathVariable long id, @Valid @RequestBody ShelfUpdate change) {
        log.info("PUT shelf {} -> evicts its cache entry", id);
        return shelves.update(id, change);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        shelves.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Triggers the shelf map regeneration and answers 202 at once.
     * ?mode=self takes the broken path (self-invocation inside ShelfMapService) for the comparison.
     */
    @PostMapping("/{id}/map")
    public ResponseEntity<Map<String, Object>> regenerateMap(@PathVariable long id,
                                                             @RequestParam(defaultValue = "async") String mode) {
        log.info("POST map of shelf {} (mode={}) on {}", id, mode, Thread.currentThread().getName());
        if (shelves.layout(id) == null) {
            throw new ShelfNotFoundException(id);
        }
        if ("self".equals(mode)) {
            maps.regenerateFromInside(id);
        } else {
            maps.regenerate(id);
        }
        return ResponseEntity.accepted().body(Map.of(
                "shelfId", id,
                "mode", mode,
                "requestThread", Thread.currentThread().getName()));
    }
}
