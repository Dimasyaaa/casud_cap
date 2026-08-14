package ru.kolagmk.casud_cap.utils;

import ru.kolagmk.casud_cap.config.CustomUserDetails;
import ru.kolagmk.casud_cap.model.User;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * утилитарный класс для работы с Spring Security
 * удобные методы для получения данных текущего аутентифицированного пользователя.
 * spring security хранит информацию о залогиненном юзере в securitycontextholder
 * этот класс просто даёт удобный доступ к этим данным
 */
public class SecurityUtils {

    /**
     * Получить текущего авторизованного пользователя
     */
    public static User getCurrentUser() {
        // получаем объект аутентификации из контекста безопасности
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // проверка что аутентификация есть и principal - это наш CustomUserDetails
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            return userDetails.getUser();
        }

        // Если пользователь не аутентифицирован
        return null;
    }
}