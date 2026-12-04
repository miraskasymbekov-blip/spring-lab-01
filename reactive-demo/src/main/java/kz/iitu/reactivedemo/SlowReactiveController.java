package kz.iitu.reactivedemo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.util.Map;

/** Lab 13, task 5: the same 400 ms wait implemented three ways. */
@RestController
public class SlowReactiveController {

    private final Duration delay;

    public SlowReactiveController(@Value("${lab.delay}") Duration delay) {
        this.delay = delay;
    }

    /** Non-blocking: a timer fires after 400 ms, no thread waits in the meantime. */
    @GetMapping("/slow")
    Mono<Map<String, Object>> slow() {
        return Mono.delay(delay)
                .map(t -> Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The mistake: blocking code pasted into a reactive app holds an event-loop thread for 400 ms. */
    @GetMapping("/blocking")
    Mono<Map<String, Object>> blocking() throws InterruptedException {
        Thread.sleep(delay);
        return Mono.just(Map.of("ok", true, "thread", Thread.currentThread().getName()));
    }

    /** The fix: the same sleep, moved off the event loop onto Reactor's pool for unavoidable blocking calls. */
    @GetMapping("/offloaded")
    Mono<Map<String, Object>> offloaded() {
        return Mono.fromCallable(() -> {
                    Thread.sleep(delay);
                    return Map.<String, Object>of("ok", true, "thread", Thread.currentThread().getName());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }
}
