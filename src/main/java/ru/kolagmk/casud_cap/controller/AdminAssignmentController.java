package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.AcknowledgementRepository;
import ru.kolagmk.casud_cap.service.CacheService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;

/**
 * контроллер для управления назначениями доков
 */
@RestController
@RequestMapping("/api/admin/assignments")
public class AdminAssignmentController {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentAssignmentRepository documentAssignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    // Сервис для управления кэшем
    @Autowired
    private CacheService cacheService;

    // Получить все назначения
    @GetMapping
    public List<DocumentAssignment> getAll() {
        return documentAssignmentRepository.findAll();
    }

    // Создать назначение (админ определяется из сессии)
    @PostMapping
    public ResponseEntity<?> create(
            @RequestParam Integer userId,
            @RequestParam Integer documentId,
            @RequestParam String dueDate
    ) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }
            Optional<User> userOpt = userRepository.findById(userId);
            Optional<Document> docOpt = documentRepository.findById(documentId);

            if (userOpt.isEmpty() || docOpt.isEmpty()) {
                return ResponseEntity.badRequest().body("Пользователь или документ не найден");
            }

            User user = userOpt.get();
            Document doc = docOpt.get();

            Optional<DocumentAssignment> existing = documentAssignmentRepository.findByDocumentAndUser(doc, user);
            if (existing.isPresent()) {
                return ResponseEntity.badRequest().body("Назначение уже существует");
            }

            DocumentAssignment assignment = new DocumentAssignment(doc, user, currentUser);

            // Устанавливаем срок
            LocalDateTime dueDateParsed = parseDueDate(dueDate);
            if (dueDateParsed != null) {
                assignment.setDueDate(dueDateParsed);
            }

            DocumentAssignment savedAssignment = documentAssignmentRepository.save(assignment);

            // Очищаем кэш назначений после создания
            cacheService.clearAssignmentsCache();

            Map<String, Object> response = new HashMap<>();
            response.put("id", savedAssignment.getId());
            response.put("message", "Назначение успешно создано");
            response.put("userId", user.getId());
            response.put("documentId", doc.getId());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Ошибка сервера: " + e.getMessage());
        }
    }

    // Пакетное назначение нескольких документов нескольким пользователям
    @PostMapping("/batch")
    @Transactional
    public ResponseEntity<Map<String, Object>> batchAssign(@RequestBody Map<String, Object> request) {
        try {
            List<Integer> documentIds = (List<Integer>) request.get("documentIds");
            List<Integer> userIds = (List<Integer>) request.get("userIds");
            Object dueDateObj = request.get("dueDate");
            String dueDate = dueDateObj != null ? dueDateObj.toString() : null;

            if (documentIds == null || documentIds.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Не указаны документы");
                return ResponseEntity.badRequest().body(error);
            }

            if (userIds == null || userIds.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Не указаны пользователи");
                return ResponseEntity.badRequest().body(error);
            }

            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("message", "Не авторизован");
                return ResponseEntity.status(401).body(error);
            }

            int created = 0;
            int alreadyExists = 0;
            List<String> existingAssignments = new ArrayList<>();

            // Парсим срок
            LocalDateTime dueDateParsed = parseDueDate(dueDate);

            // Проходим по всем документам
            for (Integer documentId : documentIds) {
                Document document = documentRepository.findById(documentId).orElse(null);
                if (document == null) continue;

                // Проходим по всем пользователям
                for (Integer userId : userIds) {
                    User user = userRepository.findById(userId).orElse(null);
                    if (user == null) continue;

                    // Проверяем - не назначен ли уже этот документ пользователю
                    Optional<DocumentAssignment> existing = documentAssignmentRepository.findByDocumentAndUser(document, user);
                    if (existing.isPresent()) {
                        alreadyExists++;
                        existingAssignments.add(document.getTitle() + " → " + user.getFullName());
                        continue;
                    }

                    // Создаём новое назначение
                    DocumentAssignment assignment = new DocumentAssignment(document, user, currentUser);

                    // Устанавливаем срок
                    if (dueDateParsed != null) {
                        assignment.setDueDate(dueDateParsed);
                    }

                    documentAssignmentRepository.save(assignment);
                    created++;
                }
            }

            // Очищаем кэш назначений после массового создания
            cacheService.clearAssignmentsCache();

            Map<String, Object> result = new HashMap<>();
            result.put("created", created);
            result.put("alreadyExists", alreadyExists);
            result.put("existingAssignments", existingAssignments);
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("message", "Ошибка сервера: " + e.getMessage());
            return ResponseEntity.status(500).body(error);
        }
    }

    // Удалить назначение с каскадным удалением подтверждений
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<String> delete(@PathVariable Long id) {
        try {
            Optional<DocumentAssignment> assignmentOpt = documentAssignmentRepository.findById(id);

            if (assignmentOpt.isEmpty()) {
                return ResponseEntity.status(404).body("ERROR:Назначение не найдено");
            }

            DocumentAssignment assignment = assignmentOpt.get();

            acknowledgementRepository.deleteByAssignment(assignment);
            documentAssignmentRepository.delete(assignment);

            // Очищаем кэш назначений после удаления
            cacheService.clearAssignmentsCache();

            return ResponseEntity.ok("SUCCESS:Назначение удалено");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("ERROR:Ошибка удаления: " + e.getMessage());
        }
    }

    private LocalDateTime parseDueDate(String dueDate) {
        if (dueDate == null || dueDate.isEmpty()) {
            return null;
        }
        try {
            if (dueDate.contains("T")) {
                // Формат: 2026-07-01T14:30 или 2026-07-01T23:59:59
                return LocalDateTime.parse(dueDate);
            } else if (dueDate.length() == 10) {
                // Формат: 2026-06-29 (только дата) - добавляем конец дня
                return LocalDateTime.parse(dueDate + "T23:59:59");
            } else {
                // Формат: 2026-07-01 14:30
                return LocalDateTime.parse(dueDate.replace(" ", "T"));
            }
        } catch (Exception e) {
            System.err.println("Error parsing dueDate '" + dueDate + "': " + e.getMessage());
            return null;
        }
    }
}