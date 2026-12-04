package kz.iitu.springlab.shelf;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Lab 13, task 3, variant 11: shelf audit every 45 s. fixedDelay, not fixedRate: it reads the database,
 * so the next run starts 45 s after the previous one FINISHED and two runs can never overlap.
 */
@Component
public class ShelfAuditJob {

    private static final Logger log = LoggerFactory.getLogger(ShelfAuditJob.class);

    private final ShelfRepository shelves;

    public ShelfAuditJob(ShelfRepository shelves) {
        this.shelves = shelves;
    }

    @Scheduled(fixedDelay = 45, initialDelay = 5, timeUnit = TimeUnit.SECONDS)
    void auditShelves() {
        long total = shelves.count();
        long overfull = shelves.countOverfull();
        log.info("shelf audit: {} of {} shelves over capacity (thread {})",
                overfull, total, Thread.currentThread().getName());
    }
}
