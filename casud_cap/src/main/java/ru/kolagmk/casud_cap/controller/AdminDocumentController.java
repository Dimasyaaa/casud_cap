package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.repository.AcknowledgementRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.FileStorageService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * контроллер для управления доками
 * api‑эндпоинты для:
 * получения
 * создания
 * удаления
 * доков пользователям
 */

@RestController
@RequestMapping("/api/admin/documents")
public class AdminDocumentController {

    //репозитории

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

    // все документы
    @GetMapping
    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    // документ по id
    @GetMapping("/{id}")
    public ResponseEntity<Document> getDocumentById(@PathVariable Integer id) {
        return documentRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // создать документ
    @PostMapping
    public Document createDocument(@RequestBody Document document) {
        document.setUploadedAt(LocalDateTime.now());
        return documentRepository.save(document);
    }

    // обновить документ
    @PutMapping("/{id}")
    public ResponseEntity<Document> updateDocument(@PathVariable Integer id, @RequestBody Document updatedDoc) {
        return documentRepository.findById(id)
                .map(doc -> {
                    doc.setTitle(updatedDoc.getTitle());
                    doc.setDescription(updatedDoc.getDescription());
                    doc.setFileName(updatedDoc.getFileName());
                    doc.setFilePath(updatedDoc.getFilePath());
                    return ResponseEntity.ok(documentRepository.save(doc));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // удаление дока с каскадным удалением всех связанных записей
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteDocument(@PathVariable Integer id) {
        try {
            if (documentRepository.existsById(id)) {
                Document document = documentRepository.findById(id).orElse(null);
                if (document != null) {

                    // сначала удаляем все связанные записи

                    // находим все назначения этого документа
                    List<DocumentAssignment> assignments = assignmentRepository.findByDocument(document);

                    // для каждого назначения удаляем подтверждения
                    for (DocumentAssignment assignment : assignments) {
                        acknowledgementRepository.deleteByAssignment(assignment);
                    }

                    // удаляем все назначения документа
                    assignmentRepository.deleteByDocument(document);

                    // удаляем сам файл
                    try {
                        fileStorageService.deleteFile(document.getFileName());
                    } catch (Exception e) {
                        // логгируем ошибку, но не прерываем удаление
                        e.printStackTrace();
                    }
                }
                // удаляем сам документ
                documentRepository.deleteById(id);
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}