package ru.kolagmk.casud_cap.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * контроллер для аутентификации пользователя
 * доступ к странице входа в систему
 */

@Controller
public class LoginController {

    // гет запрос на вход
    @GetMapping("/login")
    public String login() {
        return "login";
    }
}