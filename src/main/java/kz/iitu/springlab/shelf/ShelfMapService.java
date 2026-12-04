package kz.iitu.springlab.shelf;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Lab 13, task 2, variant 11: shelf map regeneration moved off the request thread.
 * The method takes the shelf's id, not the Shelf entity: it runs on another thread,
 * outside the caller's transaction and persistence context.
 */
@Service
public class ShelfMapService {

    private static final Logger log = LoggerFactory.getLogger(ShelfMapService.class);
    private static final Duration RENDER_TIME = Duration.ofSeconds(2);   // stands in for rendering the map image

    private final ShelfService shelves;

    public ShelfMapService(ShelfService shelves) {
        this.shelves = shelves;
    }

    @Async
    public CompletableFuture<Void> regenerate(long shelfId) {
        log.info("regenerating shelf map for {} on {}", shelfId, Thread.currentThread().getName());
        sleep(RENDER_TIME);
        shelves.mapRegenerated(shelfId);
        log.info("shelf map for {} ready on {}", shelfId, Thread.currentThread().getName());
        return CompletableFuture.completedFuture(null);
    }

    /**
     * Broken on purpose (self-invocation): "this.regenerate" does not go through the Spring proxy,
     * so @Async is ignored and the caller waits the full two seconds.
     */
    public void regenerateFromInside(long shelfId) {
        log.info("calling regenerate({}) from inside the same class on {}", shelfId, Thread.currentThread().getName());
        regenerate(shelfId);
    }

    private static void sleep(Duration d) {
        try {
            Thread.sleep(d);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
