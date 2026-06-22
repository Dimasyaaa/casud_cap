package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.repository.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * контроллер для генерации отчетов и статистики.
 * эндпоинты для получения:
 * статистики по юзерам, докам, назначениям, поручениям
 * отчета по конкретному доку с инфой о назначениях
 */

@RestController
@RequestMapping("/api/admin/reports")
public class ReportController {

    //репозитории

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    // общая стата: колво юзеров,доков итд и их статусов
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        try {
            stats.put("totalUsers", userRepository.count());
            stats.put("totalDocuments", documentRepository.count());

            List<DocumentAssignment> allAssignments = assignmentRepository.findAll();
            long totalAssignments = allAssignments.size();
            long acknowledged = allAssignments.stream()
                    .filter(DocumentAssignment::isAcknowledged)
                    .count();

            stats.put("totalAssignments", totalAssignments);
            stats.put("acknowledged", acknowledged);
            stats.put("notAcknowledged", totalAssignments - acknowledged);

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            stats.put("error", "Ошибка при получении статистики: " + e.getMessage());
            stats.put("stack", e.getStackTrace().toString());
            return ResponseEntity.status(500).body(stats);
        }
    }

    // отчет по конкретному документу
    @GetMapping("/document/{documentId}")
    public ResponseEntity<Map<String, Object>> getDocumentReport(@PathVariable Integer documentId) {
        Map<String, Object> report = new HashMap<>();

        try {
            Document doc = documentRepository.findById(documentId).orElse(null);

            if (doc == null) {
                report.put("error", "Документ не найден");
                return ResponseEntity.status(404).body(report);
            }

            report.put("documentId", doc.getId());
            report.put("documentTitle", doc.getTitle());
            report.put("documentDescription", doc.getDescription());

            List<DocumentAssignment> assignments = assignmentRepository.findByDocument(doc);
            long acknowledged = assignments.stream()
                    .filter(DocumentAssignment::isAcknowledged)
                    .count();

            report.put("totalAssignments", assignments.size());
            report.put("acknowledged", acknowledged);
            report.put("pending", assignments.size() - acknowledged);

            // инфа по каждому назначению
            List<Map<String, Object>> assignmentDetails = assignments.stream().map(assignment -> {
                Map<String, Object> detail = new HashMap<>();
                detail.put("id", assignment.getId());
                detail.put("userName", assignment.getUser().getFullName());
                detail.put("userEmail", assignment.getUser().getEmail());
                detail.put("assignedAt", assignment.getAssignedAt().toString());
                detail.put("acknowledged", assignment.isAcknowledged());
                if (assignment.isAcknowledged() && assignment.getAcknowledgedAt() != null) {
                    detail.put("acknowledgedAt", assignment.getAcknowledgedAt().toString());
                }
                return detail;
            }).collect(Collectors.toList());

            report.put("assignments", assignmentDetails);

            return ResponseEntity.ok(report);
        } catch (Exception e) {
            report.put("error", "Ошибка при получении отчёта: " + e.getMessage());
            return ResponseEntity.status(500).body(report);
        }
    }
}