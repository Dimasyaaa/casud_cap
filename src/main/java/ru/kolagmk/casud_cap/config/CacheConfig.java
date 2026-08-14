package ru.kolagmk.casud_cap.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager(
                "users",  // Кэш пользователей
                "usersByDepartment",  // Кэш пользователей по отделу
                "documents",          // Кэш документов
                "assignments",        // Кэш назначений
                "tasks"               // Кэш поручений
        );
    }
}