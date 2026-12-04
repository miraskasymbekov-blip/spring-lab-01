# Lab 13 evidence: Miras Kassymbekov, IS-2401IS, variant 11

| Variant 11 | |
|---|---|
| Cached read and store | `ShelfService.layout` · Caffeine (`maximumSize=500, expireAfterWrite=10m`) |
| @Async task | shelf map regeneration (`ShelfMapService.regenerate(long shelfId)`) |
| @Scheduled job | shelf audit, `fixedDelay = 45 s` (`ShelfAuditJob`) |
| Load test | delay **400 ms** · Tomcat pool **20** · concurrency **200** |

Machine: MacBook Air (Apple Silicon), 8 logical processors, JDK 25.0.2, Spring Boot 4.1.1.
Everything was run from IntelliJ IDEA with the shared run configurations in `.run/`; the requests are in
`requests/lab13.http`. Load generator: `oha 1.17.0`. Each `oha …` run configuration first sends
`oha -n 500 -c 50` as a warm-up, which is discarded, then measures `oha -n 2000 -c 200`.

## 1. Cache (task 1)

| Request | Time | SQL in the log |
|---|---|---|
| 1. `GET /api/shelves/1/layout` (first) | 32 ms | `select ... from shelf where id=?` (miss) |
| 2. the same again | 7 ms | none (hit) |
| 3. `PUT /api/shelves/1` (booksOnShelf 25 → 28) | | `update shelf ...`, evicts key 1 |
| 4. `GET /api/shelves/1/layout` | 8 ms | `select` again (miss), returns 28 |

`/actuator/caches` (admin): cache `shelves`, target `BoundedLocalCache`.
`cache.gets{result=hit} = 1`, `cache.gets{result=miss} = 2`.
The DTO `ShelfLayout` is cached, never the entity. `update`, `delete` and `mapRegenerated` all evict.

## 2. @Async (task 2)

| Call | Response time | Threads in the log |
|---|---|---|
| before: `@EnableAsync` commented out | **2017 ms** | `http-nio-8080-exec-2` only |
| after: `@Async` through the proxy | **7 ms** (202) | request `http-nio-8080-exec-3`, job `async-2` |
| broken: `?mode=self` (self-invocation) | **2019 ms** | `http-nio-8080-exec-2` only |

## 3. @Scheduled (task 3)

`shelf audit: 0 of 3 shelves over capacity (thread sched-1)` at 18:15:01.9, 18:15:46.9, 18:16:31.9 and 18:17:17.3,
45 s apart after the 5 s initial delay.

## 4. Little's law ceiling (task 4)

Throughput ≤ threads / time each request holds a thread = **20 / 0.4 s = 50 req/s** (platform threads).
With 200 concurrent clients the latency must then be L / λ = 200 / 50 = **4 s**.
Virtual threads remove the thread limit, so the bound becomes the clients: 200 / 0.4 s = **500 req/s**.

## 5. Results

| Configuration | Concurrency | req/s | p50, ms | p99, ms | Errors |
|---|---|---|---|---|---|
| MVC, platform threads (pool of 20) | 200 | **49.4** | 4 047 | 4 064 | 0 |
| MVC, virtual threads | 200 | **479.3** | 415 | 507 | 0 |
| WebFlux, `Mono.delay` | 200 | **481.8** | 405 | 511 | 0 |
| WebFlux, `Thread.sleep` on the event loop | 200 | **19.8** | 9 690 | 48 882 | 0 |
| WebFlux, sleep on `boundedElastic` | 200 | **177.3** | 811 | 1 614 | 0 |

Thread field: platform `Thread[#68,http-nio-8080-exec-3]`, virtual
`VirtualThread[#93,tomcat-handler-2]/runnable@ForkJoinPool-1-worker-1`, WebFlux `parallel-1`,
blocking `reactor-http-nio-5`, fixed `boundedElastic-1`.

## 6. Explanation

1. With platform threads, 20 Tomcat threads each held for 400 ms allow at most 20 / 0.4 = 50 req/s. We measured 49.4 req/s (98.8 % of the ceiling), and the extra ~1 % is the work around the sleep.
2. By Little's law the requests that do not get a thread wait in the queue: L = 200, λ = 50, so W = 4 s, which is exactly the measured p50 of 4.05 s. The latency comes from waiting for a thread, not from the work.
3. Virtual threads detach from their carrier during `sleep`, so the only bound left is the 200 clients: 200 / 0.4 = 500 req/s. We measured 479 req/s with p50 = 415 ms, which is the delay itself. WebFlux with `Mono.delay` reaches the same 482 req/s with no thread waiting at all.
4. `Thread.sleep` on the event loop holds one of the 8 `reactor-http-nio` threads for 400 ms, which predicts 8 / 0.4 = 20 req/s, and we measured 19.75. **Surprise:** p50 (9.7 s) is close to the 10 s average wait, but p99 was 48.9 s and the slowest request took over a minute. In an earlier run outside the IDE, 17 requests even timed out. A connection is pinned to one event loop, so the queues are uneven. This is why blocking a reactive server hurts the tail far more than the average.
5. `boundedElastic` moves the sleep onto a pool capped at 10 × processors = 80 threads, a ceiling of 80 / 0.4 = 200 req/s. We measured 177 req/s, with p50 = 811 ms because 120 of the 200 requests wait for a worker. It recovers only part of the loss because it brings back a bounded pool: Little's law with N = 80.

**Which one for the catalogue:** virtual threads. They gave the same throughput as WebFlux with the existing blocking
Spring MVC, JPA and Spring Security code unchanged. The next limit is the database pool (Hikari, 10 by default).
If `/api/slow` queried PostgreSQL, the ceiling would be about 10 / query time, whichever threading model we chose.

Notes: `/api/slow` exists only in the `perf` profile (`@Profile("perf")`), and only that profile sets
`lab.perf.slow-endpoint-public: true`, so the merged code keeps it denied. Virtual threads are switched on by the run
configuration `Lab13 catalogue (perf, virtual threads)` (`--spring.threads.virtual.enabled=true`). The file
`application-perf.yml` keeps `false`, so the platform-thread run stays reproducible.
