package ru.kolagmk.casud_cap.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.DocumentAssignmentRepository;
import ru.kolagmk.casud_cap.repository.DocumentRepository;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    // ==================== ОСНОВНОЙ МЕТОД ====================

    public Map<String, Object> getReportData(User currentUser, boolean showAll,
                                             String fromDateStr, String toDateStr,
                                             List<Integer> documentIds, List<Integer> userIds,
                                             List<String> departments, String taskStatusStr) {
        Map<String, Object> data = new HashMap<>();

        LocalDate fromDate = parseDate(fromDateStr);
        LocalDate toDate = parseDate(toDateStr);
        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        TaskStatus taskStatus = parseTaskStatus(taskStatusStr);

        // 1. ДОКУМЕНТЫ
        List<Document> documents = showAll ? documentRepository.findAll() : documentRepository.findByUploadedBy(currentUser);
        if (documentIds != null && !documentIds.isEmpty()) {
            documents = documents.stream().filter(d -> documentIds.contains(d.getId())).collect(Collectors.toList());
        }
        if (fromDateTime != null || toDateTime != null) {
            documents = documents.stream().filter(d -> {
                if (d.getUploadedAt() == null) return false;
                if (fromDateTime != null && d.getUploadedAt().isBefore(fromDateTime)) return false;
                if (toDateTime != null && d.getUploadedAt().isAfter(toDateTime)) return false;
                return true;
            }).collect(Collectors.toList());
        }
        data.put("selectedDocumentIds", documentIds != null ? documentIds : Collections.emptyList());

        // 2. ПОЛЬЗОВАТЕЛИ
        List<User> users = showAll ? userRepository.findAllUsersOrderByFullNameAsc() : userRepository.findByCreatedBy(currentUser);
        if (userIds != null && !userIds.isEmpty()) {
            users = users.stream().filter(u -> userIds.contains(u.getId())).collect(Collectors.toList());
        }
        if (departments != null && !departments.isEmpty()) {
            users = users.stream().filter(u -> u.getDepartment() != null && departments.contains(u.getDepartment())).collect(Collectors.toList());
        }
        // СОХРАНЯЕМ ВЫБРАННЫЕ ID ПОЛЬЗОВАТЕЛЕЙ И ОТДЕЛОВ
        data.put("selectedUserIds", userIds != null ? userIds : Collections.emptyList());
        data.put("selectedDepartments", departments != null ? departments : Collections.emptyList());

        // 3. НАЗНАЧЕНИЯ
        List<DocumentAssignment> allAssignments = assignmentRepository.findAll();
        if (fromDateTime != null || toDateTime != null) {
            allAssignments = allAssignments.stream().filter(a -> {
                if (a.getAssignedAt() == null) return false;
                if (fromDateTime != null && a.getAssignedAt().isBefore(fromDateTime)) return false;
                if (toDateTime != null && a.getAssignedAt().isAfter(toDateTime)) return false;
                return true;
            }).collect(Collectors.toList());
        }
        if (documentIds != null && !documentIds.isEmpty()) {
            allAssignments = allAssignments.stream().filter(a -> documentIds.contains(a.getDocument().getId())).collect(Collectors.toList());
        }
        if (userIds != null && !userIds.isEmpty()) {
            allAssignments = allAssignments.stream().filter(a -> userIds.contains(a.getUser().getId())).collect(Collectors.toList());
        }
        if (departments != null && !departments.isEmpty()) {
            allAssignments = allAssignments.stream().filter(a -> a.getUser().getDepartment() != null && departments.contains(a.getUser().getDepartment())).collect(Collectors.toList());
        }

        long totalAssignments = allAssignments.size();
        long acknowledgedAssignments = allAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
        long overdueAssignments = allAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
        long pendingAssignments = totalAssignments - acknowledgedAssignments - overdueAssignments;
        long acknowledgedPercent = totalAssignments > 0 ? Math.round((double) acknowledgedAssignments / totalAssignments * 100) : 0;

        data.put("totalUsers", users.size());
        data.put("totalDocuments", documents.size());
        data.put("totalAssignments", totalAssignments);
        data.put("acknowledgedAssignments", acknowledgedAssignments);
        data.put("overdueAssignments", overdueAssignments);
        data.put("pendingAssignments", pendingAssignments);
        data.put("acknowledgedPercent", acknowledgedPercent);

        // 4. ОТЧЁТ ПО ДОКУМЕНТАМ
        List<Map<String, Object>> documentReport = new ArrayList<>();
        for (Document doc : documents) {
            List<DocumentAssignment> docAssignments = allAssignments.stream().filter(a -> a.getDocument().getId().equals(doc.getId())).collect(Collectors.toList());
            long total = docAssignments.size();
            long ack = docAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = docAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            Map<String, Object> row = new HashMap<>();
            row.put("documentId", doc.getId());
            row.put("documentTitle", doc.getTitle());
            row.put("total", total);
            row.put("acknowledged", ack);
            row.put("overdue", over);
            row.put("pending", pend);
            row.put("percent", pct);
            documentReport.add(row);
        }
        data.put("documentReport", documentReport);

        // 5. ОТЧЁТ ПО ПОЛЬЗОВАТЕЛЯМ
        List<Map<String, Object>> userReport = new ArrayList<>();
        for (User user : users) {
            List<DocumentAssignment> userAssignments = allAssignments.stream().filter(a -> a.getUser().getId().equals(user.getId())).collect(Collectors.toList());
            long total = userAssignments.size();
            long ack = userAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = userAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            Map<String, Object> row = new HashMap<>();
            row.put("userId", user.getId());
            row.put("userName", user.getFullName());
            row.put("userEmail", user.getEmail());
            row.put("department", user.getDepartment() != null ? user.getDepartment() : "Не указан");
            row.put("subDepartment", user.getSubDepartment() != null ? user.getSubDepartment() : "Не указано");
            row.put("total", total);
            row.put("acknowledged", ack);
            row.put("overdue", over);
            row.put("pending", pend);
            row.put("percent", pct);
            userReport.add(row);
        }
        data.put("userReport", userReport);

        // 6. ОТЧЁТ ПО ОТДЕЛАМ (СП)
        Map<String, List<User>> usersByDepartment = users.stream()
                .filter(u -> u.getDepartment() != null && !u.getDepartment().isEmpty())
                .collect(Collectors.groupingBy(User::getDepartment));

        List<Map<String, Object>> departmentReport = new ArrayList<>();
        for (Map.Entry<String, List<User>> entry : usersByDepartment.entrySet()) {
            String dept = entry.getKey();
            List<User> deptUsers = entry.getValue();
            List<DocumentAssignment> deptAssignments = allAssignments.stream().filter(a -> dept.equals(a.getUser().getDepartment())).collect(Collectors.toList());

            long total = deptAssignments.size();
            long ack = deptAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = deptAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            Map<String, Object> row = new HashMap<>();
            row.put("department", dept);
            row.put("userCount", deptUsers.size());
            row.put("total", total);
            row.put("acknowledged", ack);
            row.put("overdue", over);
            row.put("pending", pend);
            row.put("percent", pct);
            departmentReport.add(row);
        }
        data.put("departmentReport", departmentReport);

        // 7. ОТЧЁТ ПО ВСП
        Map<String, List<User>> usersBySubDepartment = users.stream()
                .filter(u -> u.getSubDepartment() != null && !u.getSubDepartment().isEmpty())
                .collect(Collectors.groupingBy(User::getSubDepartment));

        List<Map<String, Object>> subDepartmentReport = new ArrayList<>();
        for (Map.Entry<String, List<User>> entry : usersBySubDepartment.entrySet()) {
            String subDept = entry.getKey();
            List<User> subDeptUsers = entry.getValue();
            List<DocumentAssignment> subDeptAssignments = allAssignments.stream()
                    .filter(a -> a.getUser().getSubDepartment() != null && subDept.equals(a.getUser().getSubDepartment()))
                    .collect(Collectors.toList());

            long total = subDeptAssignments.size();
            long ack = subDeptAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = subDeptAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            String department = subDeptUsers.stream()
                    .map(User::getDepartment)
                    .filter(dept -> dept != null && !dept.isEmpty())
                    .findFirst()
                    .orElse("Не указан");

            Map<String, Object> row = new HashMap<>();
            row.put("subDepartment", subDept);
            row.put("department", department);
            row.put("userCount", subDeptUsers.size());
            row.put("total", total);
            row.put("acknowledged", ack);
            row.put("overdue", over);
            row.put("pending", pend);
            row.put("percent", pct);
            subDepartmentReport.add(row);
        }
        data.put("subDepartmentReport", subDepartmentReport);

        // 8. ОТЧЁТ ПО ПОРУЧЕНИЯМ
        List<Task> allTasks = showAll ? taskRepository.findAll() : taskRepository.findByCreator(currentUser);
        if (fromDateTime != null || toDateTime != null) {
            allTasks = allTasks.stream().filter(t -> {
                if (t.getCreatedAt() == null) return false;
                if (fromDateTime != null && t.getCreatedAt().isBefore(fromDateTime)) return false;
                if (toDateTime != null && t.getCreatedAt().isAfter(toDateTime)) return false;
                return true;
            }).collect(Collectors.toList());
        }
        if (taskStatus != null) {
            allTasks = allTasks.stream().filter(t -> t.getStatus() == taskStatus).collect(Collectors.toList());
        }
        if (departments != null && !departments.isEmpty()) {
            allTasks = allTasks.stream().filter(t -> t.getAssignee() != null && t.getAssignee().getDepartment() != null && departments.contains(t.getAssignee().getDepartment())).collect(Collectors.toList());
        }

        List<Map<String, Object>> taskReport = new ArrayList<>();
        for (Task task : allTasks) {
            Map<String, Object> row = new HashMap<>();
            row.put("taskId", task.getId());
            row.put("title", task.getTitle());
            row.put("creatorName", task.getCreator() != null ? task.getCreator().getFullName() : "Не указан");
            row.put("assigneeName", task.getAssignee() != null ? task.getAssignee().getFullName() : "Не назначен");
            row.put("department", task.getAssignee() != null && task.getAssignee().getDepartment() != null ? task.getAssignee().getDepartment() : "Не указан");
            row.put("status", task.getStatus());
            row.put("createdAt", task.getCreatedAt());
            row.put("dueDate", task.getDueDate());
            row.put("completedAt", task.getCompletedAt());
            taskReport.add(row);
        }
        data.put("taskReport", taskReport);

        // Фильтры для формы
        data.put("documents", documents);
        data.put("users", users);
        data.put("departments", users.stream().map(User::getDepartment).filter(d -> d != null && !d.isEmpty()).distinct().sorted().collect(Collectors.toList()));
        data.put("taskStatuses", TaskStatus.values());
        data.put("fromDate", fromDateStr);
        data.put("toDate", toDateStr);

        return data;
    }

    // ==================== МЕТОДЫ ДЛЯ ДЕТАЛЬНЫХ ОТЧЕТОВ ====================

    /**
     * Получение детальных данных по документу
     */
    public Map<String, Object> getDocumentReportDetails(Integer documentId) {
        Document document = documentRepository.findById(documentId).orElse(null);
        if (document == null) return null;

        List<DocumentAssignment> assignments = assignmentRepository.findByDocumentWithDetails(document);

        List<Map<String, Object>> assignmentDetails = new ArrayList<>();
        for (DocumentAssignment assignment : assignments) {
            // Определяем статус
            String status;
            if (assignment.isAcknowledged()) {
                status = "Ознакомлен";
            } else if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
                status = "Просрочен";
            } else {
                status = "Ожидает";
            }

            Map<String, Object> detail = new HashMap<>();
            detail.put("userName", assignment.getUser().getFullName());
            detail.put("userEmail", assignment.getUser().getEmail());
            detail.put("department", assignment.getUser().getDepartment());
            detail.put("subDepartment", assignment.getUser().getSubDepartment());
            detail.put("assignedAt", assignment.getAssignedAt());
            detail.put("dueDate", assignment.getDueDate());
            detail.put("status", status); // ДОБАВЛЕНО
            detail.put("acknowledged", assignment.isAcknowledged());
            detail.put("acknowledgedAt", assignment.getAcknowledgedAt());
            detail.put("notes", "");
            assignmentDetails.add(detail);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("documentTitle", document.getTitle());
        result.put("assignments", assignmentDetails);
        return result;
    }

    /**
     * Получение детальных данных по пользователю
     */
    public Map<String, Object> getUserReportDetails(Integer userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return null;

        List<DocumentAssignment> assignments = assignmentRepository.findByUser(user);

        List<Map<String, Object>> assignmentDetails = new ArrayList<>();
        for (DocumentAssignment assignment : assignments) {
            // Определяем статус
            String status;
            if (assignment.isAcknowledged()) {
                status = "Ознакомлен";
            } else if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
                status = "Просрочен";
            } else {
                status = "Ожидает";
            }

            Map<String, Object> detail = new HashMap<>();
            detail.put("documentTitle", assignment.getDocument().getTitle());
            detail.put("assignedAt", assignment.getAssignedAt());
            detail.put("dueDate", assignment.getDueDate());
            detail.put("status", status); // ДОБАВЛЕНО
            detail.put("acknowledged", assignment.isAcknowledged());
            detail.put("acknowledgedAt", assignment.getAcknowledgedAt());
            detail.put("notes", "");
            assignmentDetails.add(detail);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("userName", user.getFullName());
        result.put("assignments", assignmentDetails);
        return result;
    }

    /**
     * Получение детальных данных по отделу (СП)
     */
    public Map<String, Object> getDepartmentReportDetails(String department) {
        List<User> users = userRepository.findAll().stream()
                .filter(u -> department.equals(u.getDepartment()))
                .collect(Collectors.toList());

        List<Map<String, Object>> userStats = new ArrayList<>();
        for (User user : users) {
            List<DocumentAssignment> assignments = assignmentRepository.findByUser(user);
            long total = assignments.size();
            long ack = assignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = assignments.stream()
                    .filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now()))
                    .count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            Map<String, Object> stat = new HashMap<>();
            stat.put("userName", user.getFullName());
            stat.put("userEmail", user.getEmail());
            stat.put("subDepartment", user.getSubDepartment());
            stat.put("total", total);
            stat.put("acknowledged", ack);
            stat.put("overdue", over);
            stat.put("pending", pend);
            stat.put("percent", pct);
            userStats.add(stat);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("departmentName", department);
        result.put("userStats", userStats);
        return result;
    }

    /**
     * Получение детальных данных по ВСП
     */
    public Map<String, Object> getSubDepartmentReportDetails(String subDepartment) {
        List<User> users = userRepository.findAll().stream()
                .filter(u -> subDepartment.equals(u.getSubDepartment()))
                .collect(Collectors.toList());

        List<Map<String, Object>> userStats = new ArrayList<>();
        for (User user : users) {
            List<DocumentAssignment> assignments = assignmentRepository.findByUser(user);
            long total = assignments.size();
            long ack = assignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long over = assignments.stream()
                    .filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now()))
                    .count();
            long pend = total - ack - over;
            long pct = total > 0 ? Math.round((double) ack / total * 100) : 0;

            Map<String, Object> stat = new HashMap<>();
            stat.put("userName", user.getFullName());
            stat.put("userEmail", user.getEmail());
            stat.put("department", user.getDepartment());
            stat.put("total", total);
            stat.put("acknowledged", ack);
            stat.put("overdue", over);
            stat.put("pending", pend);
            stat.put("percent", pct);
            userStats.add(stat);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("subDepartmentName", subDepartment);
        result.put("userStats", userStats);
        return result;
    }

    // ==================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ====================

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try { return LocalDate.parse(dateStr); } catch (Exception e) { return null; }
    }

    private TaskStatus parseTaskStatus(String statusStr) {
        if (statusStr == null || statusStr.isEmpty()) return null;
        try { return TaskStatus.valueOf(statusStr); } catch (Exception e) { return null; }
    }
}