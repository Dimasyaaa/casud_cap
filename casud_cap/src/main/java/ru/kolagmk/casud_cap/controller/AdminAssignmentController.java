package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

/**
 * контроллер для управления назначениями доков
 * api‑эндпоинты для:
 * получения
 * создания
 * удаления
 * назначений доков пользователям
 */

@RestController
@RequestMapping("/api/admin/assignments")
public class AdminAssignmentController {

    //репозитории

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentAssignmentRepository documentAssignmentRepository;

    // все назначения
    @GetMapping
    public List<DocumentAssignment> getAll() {
        return documentAssignmentRepository.findAll();
    }

    // создать назначение (админ определяется из сессии)
    @PostMapping
    public ResponseEntity<?> create(
            @RequestParam Integer userId,
            @RequestParam Integer documentId
    ) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }
            // Ищем юзера и док по переданным id
            Optional<User> userOpt = userRepository.findById(userId);
            Optional<Document> docOpt = documentRepository.findById(documentId);

            if (userOpt.isEmpty() || docOpt.isEmpty()) {
                return ResponseEntity.badRequest().body("Пользователь или документ не найден");
            }

            User user = userOpt.get();
            Document doc = docOpt.get();

            // проверка на дубликат
            Optional<DocumentAssignment> existing = documentAssignmentRepository.findByDocumentAndUser(doc, user);
            if (existing.isPresent()) {
                return ResponseEntity.badRequest().body("Назначение уже существует");
            }

            // новое назначение, где инициатором выступает текущий админ
            DocumentAssignment assignment = new DocumentAssignment(doc, user, currentUser);
            DocumentAssignment savedAssignment = documentAssignmentRepository.save(assignment);

            // возвращаем json, а не всю сущность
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

    //удалить назначение дока по его id
    //выполняется в рамках транзакции.
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try {
            if (documentAssignmentRepository.existsById(id)) {
                documentAssignmentRepository.deleteById(id);
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}