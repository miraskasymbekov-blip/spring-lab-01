package kz.iitu.springlab.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

/**
 * Lab 13, task 4: an endpoint that does nothing but wait, to isolate the effect of the threading model.
 * Exists only in the "perf" profile, and only that profile permits it in the API security chain,
 * so the merged code never exposes it publicly.
 */
@RestController
@Profile("perf")
public class SlowController {

    private final Duration delay;

    public SlowController(@Value("${lab.perf.slow-delay:400ms}") Duration delay) {   // variant 11: 400 ms
        this.delay = delay;
    }

    @GetMapping("/api/slow")
    public Map<String, Object> slow() throws InterruptedException {
        Thread.sleep(delay);
        return Map.of("ok", true,
                "delayMs", delay.toMillis(),
                "thread", Thread.currentThread().toString());
    }
}
