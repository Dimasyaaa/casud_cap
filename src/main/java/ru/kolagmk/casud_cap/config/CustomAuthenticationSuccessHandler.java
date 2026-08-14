package ru.kolagmk.casud_cap.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;

/**
 * Обработчик успешной аутентификации.
 *
 * - Админ всегда на /admin/dashboard
 * - Сотрудник по паролю на /user/dashboard (полный доступ к личному кабинету)
 * - Сотрудник по пропуску на /user/pending (только документы на подпись)
 */
@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    /**
     * Вызывается Spring Security после успешной аутентификации.
     * куда направить пользователя
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        // Получаем роли пользователя из токена аутентификации
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();

        // есть ли среди ролей ROLE_ADMIN
        boolean isAdmin = authorities.stream()
                .anyMatch(auth -> auth.getAuthority().equals("ROLE_ADMIN"));

        // получаем пароль из параметров запроса, чтобы определить способ входа
        String password = request.getParameter("password");
        boolean isPassEntry = (password == null || password.trim().isEmpty());

        //  флаг в сессию
        HttpSession session = request.getSession();
        session.setAttribute("passEntry", isPassEntry);

        // редирект
        if (isAdmin) {
            // Админ всегда попадает на свой дашборд
            response.sendRedirect("/admin/dashboard");
        } else {
            // Сотрудник - редирект зависит от способа входа
            if (isPassEntry) {
                // Вход по пропуску - сразу на документы
                response.sendRedirect("/user/pending");
            } else {
                // Вход по паролю - на полный дашборд
                response.sendRedirect("/user/dashboard");
            }
        }
    }
}