package ru.kolagmk.casud_cap.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST API контроллер для получения статистики и отчетов в формате JSON.
 */
@RestController
@RequestMapping("/api/admin/reports")
public class ReportController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private TaskRepository taskRepository;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            stats.put("totalUsers", userRepository.count());
            stats.put("totalDocuments", documentRepository.count());

            List<DocumentAssignment> allAssignments = assignmentRepository.findAll();
            long totalAssignments = allAssignments.size();
            long acknowledged = allAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();

            stats.put("totalAssignments", totalAssignments);
            stats.put("acknowledged", acknowledged);
            stats.put("notAcknowledged", totalAssignments - acknowledged);

            stats.put("totalTasks", taskRepository.count());
            stats.put("newTasks", taskRepository.countByStatus(TaskStatus.NEW));
            stats.put("inProgressTasks", taskRepository.countByStatus(TaskStatus.IN_PROGRESS));
            stats.put("completedTasks", taskRepository.countByStatus(TaskStatus.COMPLETED));
            stats.put("canceledTasks", taskRepository.countByStatus(TaskStatus.CANCELED));
            stats.put("reassignedTasks", taskRepository.countByStatus(TaskStatus.REASSIGNED));

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            stats.put("error", "Ошибка при получении статистики: " + e.getMessage());
            return ResponseEntity.status(500).body(stats);
        }
    }

    @GetMapping("/tasks-stats")
    public ResponseEntity<Map<String, Object>> getTasksStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            stats.put("totalTasks", taskRepository.count());
            stats.put("newTasks", taskRepository.countByStatus(TaskStatus.NEW));
            stats.put("inProgressTasks", taskRepository.countByStatus(TaskStatus.IN_PROGRESS));
            stats.put("completedTasks", taskRepository.countByStatus(TaskStatus.COMPLETED));
            stats.put("canceledTasks", taskRepository.countByStatus(TaskStatus.CANCELED));
            stats.put("reassignedTasks", taskRepository.countByStatus(TaskStatus.REASSIGNED));

            List<Task> reassignedTasks = taskRepository.findByStatus(TaskStatus.REASSIGNED);
            List<Map<String, Object>> reassignedDetails = reassignedTasks.stream().map(task -> {
                Map<String, Object> detail = new HashMap<>();
                detail.put("id", task.getId());
                detail.put("title", task.getTitle());
                detail.put("reassignedToId", task.getReassignedToId());
                detail.put("reassignedAt", task.getReassignedAt() != null ? task.getReassignedAt().toString() : null);
                detail.put("reassignComment", task.getReassignComment());
                return detail;
            }).collect(Collectors.toList());

            stats.put("reassignedTasksList", reassignedDetails);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            stats.put("error", "Ошибка при получении статистики поручений: " + e.getMessage());
            return ResponseEntity.status(500).body(stats);
        }
    }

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
            long acknowledged = assignments.stream().filter(DocumentAssignment::isAcknowledged).count();

            report.put("totalAssignments", assignments.size());
            report.put("acknowledged", acknowledged);
            report.put("pending", assignments.size() - acknowledged);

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