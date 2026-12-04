package kz.iitu.springlab.shelf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/** Lab 13: the cache really saves the second query, every write evicts, and @Async really leaves the caller's thread. */
@SpringBootTest
class ShelfCacheAndAsyncTest {

    @Autowired ShelfService service;
    @Autowired ShelfMapService maps;
    @Autowired CacheManager cacheManager;
    @MockitoSpyBean ShelfRepository repository;

    Cache cache;

    @BeforeEach
    void clearCache() {
        cache = cacheManager.getCache("shelves");
        cache.clear();
        clearInvocations(repository);
    }

    @Test
    void secondReadIsServedFromTheCache() {
        ShelfLayout first = service.layout(1L);
        ShelfLayout second = service.layout(1L);

        assertThat(second).isEqualTo(first);
        verify(repository, times(1)).findById(1L);              // one select for two reads
        assertThat(cache.get(1L).get()).isInstanceOf(ShelfLayout.class);   // the DTO, not the entity
    }

    @Test
    void updateEvictsTheEntry() {
        service.layout(2L);
        service.update(2L, new ShelfUpdate("Reading hall", 30));

        assertThat(cache.get(2L)).isNull();
        assertThat(service.layout(2L).booksOnShelf()).isEqualTo(30);  // fresh value, not the stale one
    }

    @Test
    void unknownShelfIsNotCached() {
        assertThat(service.layout(999L)).isNull();
        assertThat(cache.get(999L)).isNull();
    }

    @Test
    void asyncRegenerationRunsOnAnAsyncThread() throws Exception {
        long start = System.nanoTime();
        CompletableFuture<Void> future = maps.regenerate(3L);
        Duration returnedAfter = Duration.ofNanos(System.nanoTime() - start);

        assertThat(returnedAfter).isLessThan(Duration.ofMillis(500));
        future.get();                                            // wait for the 2 s job to finish
        assertThat(service.layout(3L).mapVersion()).isPositive();
    }

    @Test
    void selfInvocationBypassesTheProxy() {
        long start = System.nanoTime();
        maps.regenerateFromInside(3L);
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofSeconds(2));
    }
}
