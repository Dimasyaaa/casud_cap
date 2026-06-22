package ru.kolagmk.casud_cap.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * контроллер для управления перенаправлениями на дашборды
 * определяет какой дашборд показать: админ или юзер
 */

@Controller
public class DashboardController {

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/user/dashboard";
    }


    // обрабатывает юрл приложения и перенаправляет на страницу дашборда
    // точка входа в приложение
    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }
}