package kz.iitu.springlab.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Lab 13, task 2: @Async. The executor (async-, 4..8 threads, queue 50) is sized in application.yml. */
@Configuration
@EnableAsync
public class AsyncConfig { }
