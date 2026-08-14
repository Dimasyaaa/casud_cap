// Сервис для управления кэшем
package ru.kolagmk.casud_cap.service;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

@Service
public class CacheService {

    private final CacheManager cacheManager;

    public CacheService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    // Очистить весь кэш приложения
    @CacheEvict(value = {"users", "usersByDepartment", "documents", "assignments", "tasks"}, allEntries = true)
    public void clearAllCache() {
        // Метод ничего не делает, аннотация сработает автоматически
    }

    // Очистить кэш пользователей
    @CacheEvict(value = {"users", "usersByDepartment"}, allEntries = true)
    public void clearUsersCache() {
    }

    // Очистить кэш документов
    @CacheEvict(value = "documents", allEntries = true)
    public void clearDocumentsCache() {
    }

    // Очистить кэш назначений
    @CacheEvict(value = "assignments", allEntries = true)
    public void clearAssignmentsCache() {
    }

    // Очистить кэш поручений
    @CacheEvict(value = "tasks", allEntries = true)
    public void clearTasksCache() {
    }

    // Очистить кэш пользователей и назначений (при изменении пользователей)
    @CacheEvict(value = {"users", "usersByDepartment", "assignments"}, allEntries = true)
    public void clearUsersAndAssignmentsCache() {
    }
}