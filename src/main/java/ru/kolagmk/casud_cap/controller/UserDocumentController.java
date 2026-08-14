package ru.kolagmk.casud_cap.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;
import ru.kolagmk.casud_cap.service.CacheService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Optional;

import ru.kolagmk.casud_cap.service.PassService;


/**
 * Контроллер для просмотра документов пользователем
 */
@Controller
@RequestMapping("/user/documents")
public class UserDocumentController {

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private PassService passService;

    // Сервис для управления кэшем
    @Autowired
    private CacheService cacheService;

    // Страница просмотра документа перед подписанием
    @GetMapping("/view/{assignmentId}")
    public String viewDocument(@PathVariable Long assignmentId, Model model, HttpServletRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("historyView", false);

        // Передаём passEntry в модель
        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        // Находим назначение
        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);
        if (assignment == null) {
            return "redirect:/user/pending";
        }

        // Проверяем что документ назначен текущему пользователю
        if (!assignment.getUser().getId().equals(currentUser.getId())) {
            return "redirect:/user/pending";
        }

        model.addAttribute("assignment", assignment);
        model.addAttribute("document", assignment.getDocument());

        // Если текстовый файл - загружаем содержимое
        if (assignment.getDocument().getFileName().endsWith(".txt")) {
            try {
                Path filePath = Paths.get("uploads/" + assignment.getDocument().getFileName());
                String content = new String(Files.readAllBytes(filePath));
                model.addAttribute("documentContent", content);
            } catch (Exception e) {
                model.addAttribute("documentContent", "Не удалось загрузить содержимое файла");
            }
        }

        // Статистика
        List<DocumentAssignment> allAssignments = assignmentRepository.findByUser(currentUser);
        long totalCount = allAssignments.size();

        long signedCount = allAssignments.stream()
                .filter(DocumentAssignment::isAcknowledged)
                .count();

        long pendingCount = totalCount - signedCount;

        List<DocumentAssignment> signedDocuments = allAssignments.stream()
                .filter(DocumentAssignment::isAcknowledged)
                .sorted((a1, a2) -> {
                    if (a2.getAcknowledgedAt() == null) return -1;
                    if (a1.getAcknowledgedAt() == null) return 1;
                    return a2.getAcknowledgedAt().compareTo(a1.getAcknowledgedAt());
                })
                .limit(5)
                .collect(Collectors.toList());

        model.addAttribute("totalCount", totalCount);
        model.addAttribute("signedCount", signedCount);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("signedDocuments", signedDocuments);

        return "user/document-view";
    }

    // Быстрое ознакомление через AJAX
    @PostMapping("/acknowledge/quick/{assignmentId}")
    @ResponseBody
    public ResponseEntity<?> quickAcknowledge(
            @PathVariable Long assignmentId,
            @RequestBody Map<String, String> requestBody) {

        User currentUser = SecurityUtils.getCurrentUser();

        if (currentUser == null) {
            return ResponseEntity.status(401).body("Пользователь не авторизован");
        }

        // Получаем номер пропуска из запроса
        String nomkard = requestBody.get("nomkard");
        if (nomkard == null || nomkard.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Не указан номер пропуска");
        }

        // Проверяем пропуск через PassService
        Optional<User> passUserOpt = passService.authenticateByPass(nomkard.trim());

        if (passUserOpt.isEmpty()) {
            return ResponseEntity.status(403).body("Пропуск не распознан или не принадлежит вам");
        }

        User passUser = passUserOpt.get();

        // Проверяем что пропуск принадлежит текущему пользователю
        if (!passUser.getId().equals(currentUser.getId())) {
            return ResponseEntity.status(403).body("Пропуск не принадлежит вам");
        }

        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);

        if (assignment == null) {
            return ResponseEntity.badRequest().body("Документ не найден");
        }

        // Проверка что документ принадлежит текущему пользователю
        if (!assignment.getUser().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(403).body("Документ не принадлежит вам");
        }

        // Проверка что документ ещё не подписан
        if (assignment.isAcknowledged()) {
            return ResponseEntity.badRequest().body("Документ уже подписан");
        }

        // Проверка на просрочку
        if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
            return ResponseEntity.badRequest().body("Документ просрочен");
        }

        // Создаём подтверждение
        Acknowledgement acknowledgement = new Acknowledgement();
        acknowledgement.setAssignment(assignment);
        acknowledgement.setUser(currentUser);
        acknowledgementRepository.save(acknowledgement);

        // Помечаем назначение как подписанное
        assignment.setAcknowledged(true);
        assignment.setAcknowledgedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        // Очищаем кэш назначений после подписания
        cacheService.clearAssignmentsCache();

        return ResponseEntity.ok().build();
    }
}