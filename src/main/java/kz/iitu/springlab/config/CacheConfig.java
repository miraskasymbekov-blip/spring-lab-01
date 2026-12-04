package kz.iitu.springlab.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/** Lab 13, task 1: caching switched on in its own class, not on the application class. Store: Caffeine (application.yml). */
@Configuration
@EnableCaching
public class CacheConfig { }
