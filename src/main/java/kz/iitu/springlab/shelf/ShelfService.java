package kz.iitu.springlab.shelf;

import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Lab 13, task 1, variant 11: ShelfService.layout is cached in Caffeine.
 * The DTO is cached, never the entity, and every write path evicts the entry for its id.
 */
@Service
@CacheConfig(cacheNames = "shelves")
public class ShelfService {

    private final ShelfRepository shelves;
    private final Clock clock;

    public ShelfService(ShelfRepository shelves, Clock clock) {
        this.shelves = shelves;
        this.clock = clock;
    }

    @Cacheable(key = "#id", unless = "#result == null")
    @Transactional(readOnly = true)
    public ShelfLayout layout(long id) {
        return shelves.findById(id).map(ShelfLayout::of).orElse(null);
    }

    @CacheEvict(key = "#id")
    @Transactional
    public ShelfLayout update(long id, ShelfUpdate change) {
        Shelf shelf = shelves.findById(id).orElseThrow(() -> new ShelfNotFoundException(id));
        shelf.apply(change);
        return ShelfLayout.of(shelves.saveAndFlush(shelf));
    }

    @CacheEvict(key = "#id")
    @Transactional
    public void delete(long id) {
        if (!shelves.existsById(id)) {
            throw new ShelfNotFoundException(id);
        }
        shelves.deleteById(id);
    }

    /** Called by the async map regeneration when it finishes: a write path too, so it evicts. */
    @CacheEvict(key = "#id")
    @Transactional
    public void mapRegenerated(long id) {
        shelves.findById(id).ifPresent(s -> s.mapRegenerated(clock.instant()));
    }
}
