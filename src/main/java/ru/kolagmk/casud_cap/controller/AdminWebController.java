package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;
import ru.kolagmk.casud_cap.service.ReportService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * контроллер для админа.
 * эндпоинты для отображения страниц:
 * - точки входа в приложение (/ и /dashboard)
 * - панели управления
 * - управления пользователями, документами, назначениями, поручениями и отчётами.
 * - загрузки документов
 */
@Controller
public class AdminWebController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private TaskRepository taskRepository;

    // ==================== ТОЧКА ВХОДА ====================

    // обрабатывает юрл приложения и перенаправляет на страницу дашборда
    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    // определяет какой дашборд показать: админ или юзер
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication) {
        if (authentication.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/user/dashboard";
    }

    // ==================== АДМИН: ГЛАВНАЯ ====================

    // главная админа
    @GetMapping("/admin/dashboard")
    public String adminDashboard(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll) {

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("showAll", showAll);

        if (showAll) {
            // Показываем общую статистику - используем count запросы вместо загрузки всех записей
            long totalUsers = userRepository.count();
            long totalDocs = documentRepository.count();
            long totalAssignments = assignmentRepository.count();
            long acknowledged = assignmentRepository.countByIsAcknowledgedTrue();

            // Статистика по задачам
            long totalTasks = taskRepository.count();
            long completedTasks = taskRepository.countByStatus(TaskStatus.COMPLETED);
            long inProgressTasks = taskRepository.countByStatus(TaskStatus.IN_PROGRESS);

            model.addAttribute("totalUsers", totalUsers);
            model.addAttribute("totalDocuments", totalDocs);
            model.addAttribute("totalAssignments", totalAssignments);
            model.addAttribute("acknowledged", acknowledged);
            model.addAttribute("pending", totalAssignments - acknowledged);
            model.addAttribute("totalTasks", totalTasks);
            model.addAttribute("completedTasks", completedTasks);
            model.addAttribute("inProgressTasks", inProgressTasks);
        } else {
            // Показываем только статистику текущего админа
            long myUsers = userRepository.countByCreatedBy(currentUser);
            long myDocs = documentRepository.countByUploadedBy(currentUser);
            long myAssignments = assignmentRepository.countByAssignedBy(currentUser);
            long myAcknowledged = assignmentRepository.countByAssignedByAndIsAcknowledgedTrue(currentUser);

            // Статистика по задачам
            long myCreatedTasksCount = taskRepository.countByCreator(currentUser);
            long myAssignedTasksCount = taskRepository.countByAssignee(currentUser);
            long myCompletedTasks = taskRepository.countByAssigneeAndStatus(currentUser, TaskStatus.COMPLETED);
            long myInProgressTasks = taskRepository.countByAssigneeAndStatus(currentUser, TaskStatus.IN_PROGRESS);

            model.addAttribute("totalUsers", myUsers);
            model.addAttribute("totalDocuments", myDocs);
            model.addAttribute("totalAssignments", myAssignments);
            model.addAttribute("acknowledged", myAcknowledged);
            model.addAttribute("pending", myAssignments - myAcknowledged);
            model.addAttribute("totalTasks", myCreatedTasksCount);
            model.addAttribute("completedTasks", myCompletedTasks);
            model.addAttribute("inProgressTasks", myInProgressTasks);
        }

        return "admin/dashboard";
    }

    // ==================== АДМИН: ПОЛЬЗОВАТЕЛИ ====================

    // управление юзерами
    @GetMapping("/admin/users")
    public String usersList(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll) {

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("showAll", showAll);

        List<User> users;
        if (showAll) {
            // Используем оптимизированный запрос с JOIN FETCH
            users = userRepository.findAllUsersOrderByFullNameAsc();
        } else {
            // Используем оптимизированный запрос с JOIN FETCH для createdBy
            users = userRepository.findByCreatedByIdWithDetails(currentUser.getId());
        }
        model.addAttribute("users", users);

        return "admin/users";
    }

    // создание юзеров
    @GetMapping("/admin/users/create")
    public String createUserForm(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("user", new User());
        return "admin/user-form";
    }

    // обращение к юзерам
    @GetMapping("/admin/users/edit/{id}")
    public String editUserForm(@PathVariable Integer id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        User user = userRepository.findById(id).orElse(null);
        model.addAttribute("user", user);
        return "admin/user-form";
    }

    // ==================== АДМИН: ДОКУМЕНТЫ ====================

    // управление доками
    @GetMapping("/admin/documents")
    public String documentsList(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll) {

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("showAll", showAll);

        List<Document> documents;
        if (showAll) {
            documents = documentRepository.findAllWithUploadedBy();
        } else {
            documents = documentRepository.findByUploadedByIdWithDetails(currentUser.getId());
        }
        model.addAttribute("documents", documents);

        return "admin/documents";
    }

    @GetMapping("/admin/documents/edit/{id}")
    public String editDocumentForm(@PathVariable Integer id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        Document document = documentRepository.findById(id).orElse(null);
        model.addAttribute("document", document);

        // Используем оптимизированный запрос для списка пользователей
        model.addAttribute("users", userRepository.findAllUsersOrderByFullNameAsc());

        return "admin/document-form";
    }

    // ==================== АДМИН: НАЗНАЧЕНИЯ ====================

    // назначение доков
    @GetMapping("/admin/assignments")
    public String assignmentsList(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll) {

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("showAll", showAll);

        List<DocumentAssignment> assignments;
        if (showAll) {
            // Используем оптимизированный запрос с JOIN FETCH для document и user
            assignments = assignmentRepository.findAllWithDetails();
        } else {
            // Используем оптимизированный запрос с JOIN FETCH для document и user
            assignments = assignmentRepository.findByAssignedByIdWithDetails(currentUser.getId());
        }
        model.addAttribute("assignments", assignments);

        return "admin/assignments";
    }

    // создание назначения
    @GetMapping("/admin/assignments/create")
    public String createAssignmentForm(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        // Используем оптимизированные запросы с JOIN FETCH
        List<User> users = userRepository.findAllUsersOrderByFullNameAsc();
        List<Document> documents = documentRepository.findAllWithUploadedBy();

        // Получаем уникальные отделы из списка пользователей
        List<String> departments = users.stream()
                .map(User::getDepartment)
                .filter(dept -> dept != null && !dept.trim().isEmpty())
                .distinct()
                .sorted()
                .collect(java.util.stream.Collectors.toList());

        model.addAttribute("users", users);
        model.addAttribute("documents", documents);
        model.addAttribute("departments", departments);

        return "admin/assignment-form";
    }

    // ==================== АДМИН: ОТЧЁТЫ ====================

    // отчёты
    @GetMapping("/admin/reports")
    public String reportsPage(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll,
            @RequestParam(value = "fromDate", required = false) String fromDate,
            @RequestParam(value = "toDate", required = false) String toDate,
            @RequestParam(value = "documentIds", required = false) List<Integer> documentIds,
            @RequestParam(value = "userIds", required = false) List<Integer> userIds,
            @RequestParam(value = "departments", required = false) List<String> departments,
            @RequestParam(value = "taskStatus", required = false) String taskStatus) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            model.addAttribute("currentUser", currentUser);
            model.addAttribute("showAll", showAll);

            // Получаем данные отчёта через сервис
            Map<String, Object> reportData = reportService.getReportData(
                    currentUser, showAll, fromDate, toDate,
                    documentIds, userIds, departments, taskStatus);

            // Добавляем все данные в модель
            model.addAllAttributes(reportData);

            // Добавляем список ВСП для фильтрации
            List<String> subDepartments = userRepository.findAll().stream()
                    .map(User::getSubDepartment)
                    .filter(subDept -> subDept != null && !subDept.trim().isEmpty())
                    .distinct()
                    .sorted()
                    .collect(Collectors.toList());
            model.addAttribute("subDepartments", subDepartments);

            return "admin/reports";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки отчётов: " + e.getMessage());
            return "admin/reports";
        }
    }

    @GetMapping("/admin/reports/document/{id}")
    public String documentReport(@PathVariable Integer id, Model model) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            model.addAttribute("currentUser", currentUser);

            Document document = documentRepository.findById(id).orElse(null);
            if (document == null) {
                model.addAttribute("error", "Документ не найден");
                return "error";
            }

            model.addAttribute("document", document);

            // Используем оптимизированный запрос с JOIN FETCH
            List<DocumentAssignment> assignments = assignmentRepository.findByDocumentWithDetails(document);

            List<Map<String, Object>> assignmentDetails = new java.util.ArrayList<>();
            for (DocumentAssignment assignment : assignments) {
                Map<String, Object> detail = new java.util.HashMap<>();
                detail.put("id", assignment.getId());
                detail.put("userName", assignment.getUser().getFullName());
                detail.put("userEmail", assignment.getUser().getEmail());
                detail.put("assignedAt", assignment.getAssignedAt());
                detail.put("dueDate", assignment.getDueDate());
                detail.put("acknowledged", assignment.isAcknowledged());

                boolean isOverdue = !assignment.isAcknowledged() && assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now());
                String status;

                if (assignment.isAcknowledged()) {
                    status = "Ознакомлен";
                    detail.put("acknowledgedAt", assignment.getAcknowledgedAt());
                    List<Acknowledgement> acknowledgements = acknowledgementRepository.findByAssignment(assignment);
                    if (!acknowledgements.isEmpty()) {
                        detail.put("notes", acknowledgements.get(0).getNotes());
                    } else {
                        detail.put("notes", null);
                    }
                } else if (isOverdue) {
                    status = "Просрочен";
                    detail.put("acknowledgedAt", null);
                    detail.put("notes", null);
                } else {
                    status = "Ожидает";
                    detail.put("acknowledgedAt", null);
                    detail.put("notes", null);
                }

                // ДОБАВЛЕНО: поле status, которое ожидает HTML-шаблон
                detail.put("status", status);

                assignmentDetails.add(detail);
            }

            long acknowledged = assignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long totalAssignments = assignments.size();

            model.addAttribute("totalAssignments", totalAssignments);
            model.addAttribute("acknowledged", acknowledged);
            model.addAttribute("pending", totalAssignments - acknowledged);
            model.addAttribute("assignments", assignmentDetails);

            return "admin/document-report";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки отчёта: " + e.getMessage());
            return "error";
        }
    }

    // Подробная информация по пользователю
    @GetMapping("/admin/reports/user/{userId}")
    public String reportUserDetails(@PathVariable Integer userId, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        User targetUser = userRepository.findById(userId).orElse(null);
        if (targetUser == null) {
            model.addAttribute("error", "Пользователь не найден");
            return "admin/user-report";
        }

        // Получаем все назначения этого пользователя
        List<DocumentAssignment> userAssignments = assignmentRepository.findByUser(targetUser);

        long total = userAssignments.size();
        long ack = userAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
        long pend = total - ack;

        // Формируем детализацию для таблицы
        List<Map<String, Object>> assignmentsDetails = new ArrayList<>();
        for (DocumentAssignment da : userAssignments) {
            Map<String, Object> detail = new HashMap<>();
            detail.put("documentTitle", da.getDocument().getTitle());
            detail.put("assignedAt", da.getAssignedAt());
            detail.put("dueDate", da.getDueDate());
            detail.put("acknowledged", da.isAcknowledged());
            detail.put("acknowledgedAt", da.getAcknowledgedAt());

            boolean isOverdue = !da.isAcknowledged() && da.getDueDate() != null && da.getDueDate().isBefore(LocalDateTime.now());
            String status;

            if (da.isAcknowledged()) {
                status = "Ознакомлен";
                List<Acknowledgement> acks = acknowledgementRepository.findByAssignment(da);
                detail.put("notes", acks.isEmpty() ? null : acks.get(0).getNotes());
            } else if (isOverdue) {
                status = "Просрочен";
                detail.put("notes", null);
            } else {
                status = "Ожидает";
                detail.put("notes", null);
            }

            // ДОБАВЛЕНО: поле status, которое ожидает HTML-шаблон
            detail.put("status", status);

            assignmentsDetails.add(detail);
        }

        model.addAttribute("targetUser", targetUser);
        model.addAttribute("totalAssignments", total);
        model.addAttribute("acknowledged", ack);
        model.addAttribute("pending", pend);
        model.addAttribute("assignments", assignmentsDetails);

        return "admin/user-report";
    }

    // Подробная информация по отделу (СП)
    @GetMapping("/admin/reports/department")
    public String reportDepartmentDetails(@RequestParam String deptName, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("departmentName", deptName);

        // Находим всех пользователей этого отдела
        List<User> deptUsers = userRepository.findAll().stream()
                .filter(u -> deptName.equals(u.getDepartment()))
                .collect(Collectors.toList());

        long totalUsers = deptUsers.size();
        long totalAssignments = 0;
        long acknowledged = 0;
        long pending = 0;

        List<Map<String, Object>> userStats = new ArrayList<>();

        for (User user : deptUsers) {
            List<DocumentAssignment> userAssignments = assignmentRepository.findByUser(user);
            long uTotal = userAssignments.size();
            long uAck = userAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long uOverdue = userAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long uPend = uTotal - uAck - uOverdue;

            totalAssignments += uTotal;
            acknowledged += uAck;
            pending += uPend;

            Map<String, Object> stat = new HashMap<>();
            stat.put("userName", user.getFullName());
            stat.put("userEmail", user.getEmail());
            stat.put("subDepartment", user.getSubDepartment() != null ? user.getSubDepartment() : "Не указано"); // ДОБАВЛЕНО
            stat.put("total", uTotal);
            stat.put("acknowledged", uAck);
            stat.put("overdue", uOverdue); // ДОБАВЛЕНО: поле overdue, которое ожидает HTML-шаблон
            stat.put("pending", uPend);
            stat.put("percent", uTotal > 0 ? Math.round((double) uAck / uTotal * 100) : 0);
            userStats.add(stat);
        }

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalAssignments", totalAssignments);
        model.addAttribute("acknowledged", acknowledged);
        model.addAttribute("pending", pending);
        model.addAttribute("userStats", userStats);

        return "admin/department-report";
    }

    // Подробная информация по ВСП (внутреннему структурному подразделению)
    @GetMapping("/admin/reports/subDepartment")
    public String reportSubDepartmentDetails(@RequestParam String subDeptName, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("subDepartmentName", subDeptName);

        // Находим всех пользователей этого ВСП
        List<User> subDeptUsers = userRepository.findAll().stream()
                .filter(u -> subDeptName.equals(u.getSubDepartment()))
                .collect(Collectors.toList());

        if (subDeptUsers.isEmpty()) {
            model.addAttribute("error", "ВСП не найдено или нет пользователей");
            return "admin/subdepartment-report";
        }

        // Получаем название СП из первого пользователя
        String departmentName = subDeptUsers.get(0).getDepartment();
        model.addAttribute("departmentName", departmentName);

        long totalUsers = subDeptUsers.size();
        long totalAssignments = 0;
        long acknowledged = 0;
        long pending = 0;

        List<Map<String, Object>> userStats = new ArrayList<>();

        for (User user : subDeptUsers) {
            List<DocumentAssignment> userAssignments = assignmentRepository.findByUser(user);
            long uTotal = userAssignments.size();
            long uAck = userAssignments.stream().filter(DocumentAssignment::isAcknowledged).count();
            long uOverdue = userAssignments.stream().filter(a -> !a.isAcknowledged() && a.getDueDate() != null && a.getDueDate().isBefore(LocalDateTime.now())).count();
            long uPend = uTotal - uAck - uOverdue;

            totalAssignments += uTotal;
            acknowledged += uAck;
            pending += uPend;

            Map<String, Object> stat = new HashMap<>();
            stat.put("userName", user.getFullName());
            stat.put("userEmail", user.getEmail());
            stat.put("department", user.getDepartment() != null ? user.getDepartment() : "Не указано"); // ДОБАВЛЕНО
            stat.put("total", uTotal);
            stat.put("acknowledged", uAck);
            stat.put("overdue", uOverdue); // ДОБАВЛЕНО: поле overdue, которое ожидает HTML-шаблон
            stat.put("pending", uPend);
            stat.put("percent", uTotal > 0 ? Math.round((double) uAck / uTotal * 100) : 0);
            userStats.add(stat);
        }

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalAssignments", totalAssignments);
        model.addAttribute("acknowledged", acknowledged);
        model.addAttribute("pending", pending);
        model.addAttribute("userStats", userStats);

        return "admin/subdepartment-report";
    }

    // ==================== ВЕБ: ДОКУМЕНТЫ (загрузка) ====================

    // список всех документов системы с доп инфой
    @GetMapping("/web/documents")
    public String listDocuments(Model model, HttpSession session) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser != null) {
                model.addAttribute("currentUser", currentUser);
            }

            // Используем оптимизированный запрос с JOIN FETCH
            model.addAttribute("documents", documentRepository.findAllWithUploadedBy());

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

    // форма загрузки нового документа
    @GetMapping("/web/documents/upload")
    public String showUploadForm(Model model) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return "redirect:/login";
            }

            model.addAttribute("currentUser", currentUser);

            // Используем оптимизированный запрос для списка пользователей
            List<User> admins = userRepository.findAllUsersOrderByFullNameAsc().stream()
                    .filter(u -> u.getRole() == Role.ROLE_ADMIN)
                    .collect(java.util.stream.Collectors.toList());
            model.addAttribute("users", admins);

            return "documents/upload";
        } catch (Exception e) {
            System.err.println("Ошибка загрузки списка пользователей: " + e.getMessage());
            model.addAttribute("error", "Не удалось загрузить список пользователей");
            return "error";
        }
    }
}