package ru.kolagmk.casud_cap.utils;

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

    public static User getCurrentUser() {
        // получаем объект аутентификации из контекста security
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // проверяем что аутентификация есть и пользователь действительно залогинен
        if (authentication != null && authentication.isAuthenticated() &&
                authentication.getPrincipal() instanceof User) {
            // возвращаем пользователя (приводим к нашему типу User)
            return (User) authentication.getPrincipal();
        }
        return null;
    }

    //получает id текущего пользователя
    public static Integer getCurrentUserId() {
        User user = getCurrentUser();
        return user != null ? user.getId() : null;
    }
}