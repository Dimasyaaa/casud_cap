package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Контроллер для просмотра документов из истории
 */
@Controller
@RequestMapping("/user/history")
public class UserHistoryController {

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    // Просмотр документа из истории (без возможности подписания)
    // Просмотр документа из истории (подписанный ИЛИ просроченный)
    @GetMapping("/view/{assignmentId}")
    public String viewDocument(@PathVariable Integer assignmentId,
                               Model model,
                               HttpServletRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login/pass";
        }

        // Находим назначение
        DocumentAssignment assignment = assignmentRepository.findByIdAndUser(assignmentId, currentUser)
                .orElse(null);

        if (assignment == null) {
            return "redirect:/user/history";
        }

        // просмотр если Документ подписан ИЛИ Документ просрочен (не подписан и срок прошёл)
        boolean isOverdue = assignment.getDueDate() != null &&
                assignment.getDueDate().isBefore(java.time.LocalDateTime.now());

        if (!assignment.isAcknowledged() && !isOverdue) {
            // Неподписанный и не просроченный — должен открываться через /user/documents/view
            return "redirect:/user/history";
        }

        // Передаём данные в шаблон
        model.addAttribute("document", assignment.getDocument());
        model.addAttribute("assignment", assignment);
        model.addAttribute("currentUser", currentUser);

        // Получаем флаг входа по пропуску из сессии
        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        // Флаг что это просмотр из истории (скрываем блок подписи)
        model.addAttribute("historyView", true);

        return "user/document-view";
    }
}