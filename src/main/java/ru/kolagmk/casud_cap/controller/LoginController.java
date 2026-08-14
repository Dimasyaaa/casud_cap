package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.config.CustomUserDetails;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.service.CacheService;
import ru.kolagmk.casud_cap.service.PassService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.util.Collections;
import java.util.Optional;

@Controller
public class LoginController {

    @Autowired
    private PassService passService;

    @Autowired
    private CacheService cacheService;

    // вход по логину
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // вход по пропуску
    @GetMapping("/login/pass")
    public String passLoginPage() {
        return "login-pass";
    }

    //
    @PostMapping("/login/pass")
    public String loginByPass(
            @RequestParam String nomkard,
            HttpSession session
    ) {
        try {
            System.out.println("Вход по пропуску: nomkard=" + nomkard );

            // аутентификация через сервис пропусков
            Optional<User> userOpt = passService.authenticateByPass(nomkard);

            if (userOpt.isEmpty()) {
                System.out.println(" Пользователь не найден");
                return "redirect:/login/pass?error=true";
            }

            User user = userOpt.get();
            System.out.println("Пользователь найден: " + user.getFullName());

            // админ не может входить по пропуску
            if (user.getRole() == Role.ROLE_ADMIN) {
                return "redirect:/login/pass?error=admin";
            }

            // создаём аутентификацию
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    new CustomUserDetails(user),
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority(user.getRole().name()))
            );

            SecurityContextHolder.getContext().setAuthentication(auth);
            session.setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    SecurityContextHolder.getContext()
            );
            session.setAttribute("passEntry", true);

            cacheService.clearAllCache();
            return "redirect:/user/pending";

        } catch (Exception e) {
            System.out.println("Ошибка: " + e.getMessage());
            e.printStackTrace();
            return "redirect:/login/pass?error=server";
        }
    }
}