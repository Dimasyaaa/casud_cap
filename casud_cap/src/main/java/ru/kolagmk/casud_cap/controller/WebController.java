package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.stream.Collectors;

/**
 * контроллер для веб‑запросов,связанных с доками
 * эндпоинты для:
 * отображения списка всех документов
 * показ формы загрузки новых документов
 */

@Controller
@RequestMapping("/web")
public class WebController {

    // репозитории
    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    //список всех доков системы с доп инфой
    @GetMapping("/documents")
    public String listDocuments(Model model, HttpSession session) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser != null) {
                model.addAttribute("currentUser", currentUser);
            }

            model.addAttribute("documents", documentRepository.findAll());

            String successMessage = (String) session.getAttribute("uploadSuccess");
            if (successMessage != null) {
                model.addAttribute("successMessage", successMessage);
                session.removeAttribute("uploadSuccess");
            }

            return "documents/list";
        } catch (Exception e) {
            System.err.println("Ошибка загрузки документов: " + e.getMessage());
            model.addAttribute("error", "Не удалось загрузить список документов");
            return "error";
        }
    }

    //форма загрузки нового документа
    @GetMapping("/documents/upload")
    public String showUploadForm(Model model) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return "redirect:/login";
            }

            model.addAttribute("currentUser", currentUser);

            // Показываем только администраторов в списке загрузки
            List<User> admins = userRepository.findAll().stream()
                    .filter(u -> u.getRole() == Role.ROLE_ADMIN)
                    .collect(Collectors.toList());
            model.addAttribute("users", admins);

            return "documents/upload";
        } catch (Exception e) {
            System.err.println("Ошибка загрузки списка пользователей: " + e.getMessage());
            model.addAttribute("error", "Не удалось загрузить список пользователей");
            return "error";
        }
    }
}