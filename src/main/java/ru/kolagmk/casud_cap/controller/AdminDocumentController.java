package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.repository.AcknowledgementRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.CacheService;
import ru.kolagmk.casud_cap.service.FileStorageService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * контроллер для управления доками
 */
@RestController
@RequestMapping("/api/admin/documents")
public class AdminDocumentController {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorageService fileStorageService;

    // Сервис для управления кэшем
    @Autowired
    private CacheService cacheService;

    // Получить все документы
    @GetMapping
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    // Получить документ по id
    @GetMapping("/{id}")
    public ResponseEntity<Document> getDocumentById(@PathVariable Integer id) {
        return documentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Создать документ
    @PostMapping
    public ResponseEntity<Map<String, Object>> createDocument(@RequestBody Document document) {
        // Если название пустое - используем имя файла без расширения
        if (document.getTitle() == null || document.getTitle().trim().isEmpty()) {
            document.setTitle(extractTitleFromFileName(document.getFileName()));
        }

        document.setUploadedAt(LocalDateTime.now());
        Document saved = documentRepository.save(document);

        // Очищаем кэш документов после создания
        cacheService.clearDocumentsCache();

        Map<String, Object> response = new HashMap<>();
        response.put("id", saved.getId());
        response.put("message", "Документ успешно создан");
        return ResponseEntity.ok(response);
    }

    /**
     * Извлечение названия документа из имени файла
     * Убирает расширение и пробелы
     */
    private String extractTitleFromFileName(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return "Без названия";
        }

        // Убираем расширение
        String title = fileName;
        int lastDotIndex = fileName.lastIndexOf('.');
        if (lastDotIndex > 0) {
            title = fileName.substring(0, lastDotIndex);
        }

        // Убираем пробелы по краям
        title = title.trim();

        // Если после очистки пустое - возвращаем дефолтное
        if (title.isEmpty()) {
            return "Без названия";
        }

        return title;
    }

    // Обновить документ
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateDocument(@PathVariable Integer id, @RequestBody Document updatedDoc) {
        return documentRepository.findById(id)
                .map(doc -> {
                    // Обновляем только если значения не null
                    if (updatedDoc.getTitle() != null && !updatedDoc.getTitle().trim().isEmpty()) {
                        doc.setTitle(updatedDoc.getTitle());
                    }

                    if (updatedDoc.getDescription() != null) {
                        doc.setDescription(updatedDoc.getDescription());
                    }

                    // fileName обновляем ТОЛЬКО если он передан (не null)
                    if (updatedDoc.getFileName() != null && !updatedDoc.getFileName().trim().isEmpty()) {
                        doc.setFileName(updatedDoc.getFileName());
                    }

                    documentRepository.save(doc);

                    // Очищаем кэш документов после обновления
                    cacheService.clearDocumentsCache();

                    Map<String, Object> response = new HashMap<>();
                    response.put("id", doc.getId());
                    response.put("message", "Документ успешно обновлён");
                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Удаление документа с каскадным удалением всех связанных записей
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteDocument(@PathVariable Integer id) {
        try {
            Document document = documentRepository.findById(id).orElse(null);

            if (document == null) {
                return ResponseEntity.notFound().build();
            }

            // Находим все назначения этого документа
            List<DocumentAssignment> assignments = assignmentRepository.findByDocument(document);

            // Для каждого назначения удаляем подтверждения
            for (DocumentAssignment assignment : assignments) {
                acknowledgementRepository.deleteByAssignment(assignment);
            }

            // Удаляем все назначения документа
            for (DocumentAssignment assignment : assignments) {
                assignmentRepository.delete(assignment);
            }

            // Удаляем сам файл
            try {
                fileStorageService.deleteFile(document.getFileName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            // Удаляем сам документ
            documentRepository.delete(document);

            // Очищаем кэш документов и назначений после удаления
            cacheService.clearDocumentsCache();
            cacheService.clearAssignmentsCache();

            return ResponseEntity.noContent().build();

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}