package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;
import ru.kolagmk.casud_cap.service.FileStorageService;
import ru.kolagmk.casud_cap.service.PassService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * контроллер для пользователя и его возможностей
 * эндпоинты для:
 * - отображения дашборда юзера с статой
 * - просмотра доков, ожидающих подписи
 * - истории ознакомлений с доками
 * - создания поручений (API)
 * - управления статусами поручений (API)
 */
@Controller
@RequestMapping("/user")
public class UserWebController {

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private FileStorageService fileStorageService;

    @Autowired
    private PassService passService;

    // ==================== HTML СТРАНИЦЫ ====================

    // личный кабинет пользователя
    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpServletRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }

        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        if (Boolean.TRUE.equals(passEntry)) {
            return "redirect:/user/pending";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "dashboard");

        // документы на подпись
        List<DocumentAssignment> pendingAssignments =
                assignmentRepository.findPendingAssignments(currentUser);
        model.addAttribute("pendingCount", pendingAssignments.size());
        model.addAttribute("pendingAssignments", pendingAssignments);

        // статистика по поручениям
        List<Task> assignedTasks = taskRepository.findByAssignee(currentUser);
        List<Task> createdTasks = taskRepository.findByCreator(currentUser);

        long assignedTasksCount = assignedTasks.size();
        long createdTasksCount = createdTasks.size();

        long completedTasksCount = assignedTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long inProgressTasksCount = assignedTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
        long newTasksCount = assignedTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.NEW).count();

        // последние 3 поручения
        List<Task> recentTasks = assignedTasks.stream()
                .sorted((t1, t2) -> t2.getCreatedAt().compareTo(t1.getCreatedAt()))
                .limit(3)
                .collect(Collectors.toList());

        model.addAttribute("assignedTasksCount", assignedTasksCount);
        model.addAttribute("createdTasksCount", createdTasksCount);
        model.addAttribute("completedTasksCount", completedTasksCount);
        model.addAttribute("inProgressTasksCount", inProgressTasksCount);
        model.addAttribute("newTasksCount", newTasksCount);
        model.addAttribute("recentTasks", recentTasks);

        return "user/dashboard";
    }

    // список назначенных документов
    @GetMapping("/pending")
    public String pendingDocuments(
            Model model,
            HttpServletRequest request,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "5") int size
    ) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "pending");

        // Передаём passEntry в модель
        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        // Получаем все документы на ознакомление
        List<DocumentAssignment> allPendingAssignments =
                assignmentRepository.findPendingAssignments(currentUser);

        // Общее количество документов
        int totalDocuments = allPendingAssignments.size();

        // Пагинация
        int totalPages = (int) Math.ceil((double) totalDocuments / size);

        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, totalDocuments);

        List<DocumentAssignment> pendingAssignments;
        if (fromIndex < totalDocuments) {
            pendingAssignments = allPendingAssignments.subList(fromIndex, toIndex);
        } else {
            pendingAssignments = new ArrayList<>();
        }

        model.addAttribute("pendingAssignments", pendingAssignments);
        model.addAttribute("totalDocuments", totalDocuments);  // Общее количество
        model.addAttribute("currentPageNum", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("hasNext", page < totalPages - 1);
        model.addAttribute("hasPrevious", page > 0);

        return "user/pending";
    }

    // история ознакомлений
    @GetMapping("/history")
    public String history(
            Model model,
            HttpServletRequest request,
            @RequestParam(value = "overduePage", defaultValue = "0") int overduePage,
            @RequestParam(value = "historyPage", defaultValue = "0") int historyPage,
            @RequestParam(value = "signedPage", defaultValue = "0") int signedPage,
            @RequestParam(value = "size", defaultValue = "3") int size
    ) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }

        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "history");

        // просроченные документы
        List<DocumentAssignment> allOverdue = assignmentRepository.findOverdueAssignments(currentUser);
        int totalOverdue = allOverdue.size();
        int overdueTotalPages = (int) Math.ceil((double) totalOverdue / size);

        int overdueFromIndex = overduePage * size;
        int overdueToIndex = Math.min(overdueFromIndex + size, totalOverdue);

        List<DocumentAssignment> overdueAssignments;
        if (overdueFromIndex < totalOverdue) {
            overdueAssignments = allOverdue.subList(overdueFromIndex, overdueToIndex);
        } else {
            overdueAssignments = new ArrayList<>();
        }

        model.addAttribute("overdueAssignments", overdueAssignments);
        model.addAttribute("totalOverdueDocuments", totalOverdue);
        model.addAttribute("overdueCurrentPage", overduePage);
        model.addAttribute("overdueTotalPages", overdueTotalPages);
        model.addAttribute("overdueHasNext", overduePage < overdueTotalPages - 1);
        model.addAttribute("overdueHasPrevious", overduePage > 0);

        // история подписаний
        List<Acknowledgement> allHistory = acknowledgementRepository.findByUser(currentUser);
        int totalHistory = allHistory.size();
        int historyTotalPages = (int) Math.ceil((double) totalHistory / size);

        int historyFromIndex = historyPage * size;
        int historyToIndex = Math.min(historyFromIndex + size, totalHistory);

        List<Acknowledgement> history;
        if (historyFromIndex < totalHistory) {
            history = allHistory.subList(historyFromIndex, historyToIndex);
        } else {
            history = new ArrayList<>();
        }

        model.addAttribute("history", history);
        model.addAttribute("totalHistoryDocuments", totalHistory);
        model.addAttribute("historyCurrentPage", historyPage);
        model.addAttribute("historyTotalPages", historyTotalPages);
        model.addAttribute("historyHasNext", historyPage < historyTotalPages - 1);
        model.addAttribute("historyHasPrevious", historyPage > 0);

        // подписанные документы
        List<DocumentAssignment> allSigned = assignmentRepository.findAcknowledgedAssignments(currentUser);
        int totalSigned = allSigned.size();
        int signedTotalPages = (int) Math.ceil((double) totalSigned / size);

        int signedFromIndex = signedPage * size;
        int signedToIndex = Math.min(signedFromIndex + size, totalSigned);

        List<DocumentAssignment> acknowledgedAssignments;
        if (signedFromIndex < totalSigned) {
            acknowledgedAssignments = allSigned.subList(signedFromIndex, signedToIndex);
        } else {
            acknowledgedAssignments = new ArrayList<>();
        }

        model.addAttribute("acknowledgedAssignments", acknowledgedAssignments);
        model.addAttribute("totalSignedDocuments", totalSigned);
        model.addAttribute("signedCurrentPage", signedPage);
        model.addAttribute("signedTotalPages", signedTotalPages);
        model.addAttribute("signedHasNext", signedPage < signedTotalPages - 1);
        model.addAttribute("signedHasPrevious", signedPage > 0);

        return "user/history";
    }

    // страница подтверждения документа
    @GetMapping("/acknowledge/{assignmentId}")
    public String acknowledgePage(@PathVariable Long assignmentId, Model model, HttpServletRequest request) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/login";
        }

        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);

        if (assignment == null) {
            return "redirect:/user/pending";
        }

        // Проверка что документ принадлежит текущему пользователю
        if (!assignment.getUser().getId().equals(currentUser.getId())) {
            return "redirect:/user/pending";
        }

        // Проверка на просрочку
        if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
            return "redirect:/user/pending?error=overdue";
        }

        // Передаём passEntry в модель
        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("assignment", assignment);

        return "user/acknowledge";
    }

    // подтверждение документа
    @PostMapping("/acknowledge/{assignmentId}")
    public String acknowledge(@PathVariable Long assignmentId,
                              @RequestParam(required = false) String notes,
                              @RequestParam String nomkard,
                              Model model,
                              HttpServletRequest request) {

        User currentUser = SecurityUtils.getCurrentUser();
        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);

        if (currentUser == null || assignment == null || assignment.isAcknowledged()) {
            return "redirect:/user/pending";
        }

        // Проверка что документ принадлежит текущему пользователю
        if (!assignment.getUser().getId().equals(currentUser.getId())) {
            return "redirect:/user/pending";
        }

        // Проверка на просрочку
        if (assignment.getDueDate() != null && assignment.getDueDate().isBefore(LocalDateTime.now())) {
            return "redirect:/user/pending?error=overdue";
        }

        // Передаём passEntry в модель
        Boolean passEntry = (Boolean) request.getSession().getAttribute("passEntry");
        model.addAttribute("passEntry", Boolean.TRUE.equals(passEntry));

        // ПРОВЕРКА ПРОПУСКА ЧЕРЕЗ ВНЕШНИЙ API
        if (nomkard == null || nomkard.trim().isEmpty()) {
            model.addAttribute("error", "Необходимо ввести номер пропуска");
            model.addAttribute("assignment", assignment);
            model.addAttribute("currentUser", currentUser);
            return "user/acknowledge";
        }

        try {
            java.util.Optional<User> passUserOpt = passService.authenticateByPass(nomkard.trim());

            if (passUserOpt.isEmpty()) {
                model.addAttribute("error", "Пропуск не распознан. Попробуйте ещё раз.");
                model.addAttribute("assignment", assignment);
                model.addAttribute("currentUser", currentUser);
                return "user/acknowledge";
            }

            User passUser = passUserOpt.get();

            // Проверяем что пропуск принадлежит текущему пользователю
            if (!passUser.getId().equals(currentUser.getId())) {
                model.addAttribute("error", "Пропуск не принадлежит вам. Подписание невозможно.");
                model.addAttribute("assignment", assignment);
                model.addAttribute("currentUser", currentUser);
                return "user/acknowledge";
            }

            // Если все проверки пройдены - подписываем документ
            assignment.setAcknowledged(true);
            assignment.setAcknowledgedAt(LocalDateTime.now());
            assignmentRepository.save(assignment);

            Acknowledgement acknowledgement = new Acknowledgement(assignment, currentUser, notes);
            acknowledgementRepository.save(acknowledgement);

            return "redirect:/user/history";

        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка проверки пропуска. Попробуйте позже.");
            model.addAttribute("assignment", assignment);
            model.addAttribute("currentUser", currentUser);
            return "user/acknowledge";
        }
    }

    // ==================== REST API ДЛЯ ПОРУЧЕНИЙ ====================

    // создать поручение без файла
    @PostMapping("/api/tasks")
    @ResponseBody
    public ResponseEntity<String> createTask(@RequestBody Task task) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }

            // проверка исполнителя
            if (task.getAssignee() == null || task.getAssignee().getId() == null) {
                return ResponseEntity.badRequest().body("Не указан исполнитель");
            }

            Integer assigneeId = task.getAssignee().getId();
            User assignee = userRepository.findById(assigneeId).orElse(null);

            if (assignee == null) {
                return ResponseEntity.badRequest().body("Исполнитель не найден");
            }

            // проверка отдела
            if (!currentUser.getDepartment().equals(assignee.getDepartment())) {
                return ResponseEntity.badRequest().body("Нельзя давать поручения в другой отдел");
            }

            // проверка на самого себя
            if (currentUser.getId().equals(assignee.getId())) {
                return ResponseEntity.badRequest().body("Нельзя дать поручение самому себе");
            }

            // проверка родительского поручения
            if (task.getParentTask() != null && task.getParentTask().getId() != null) {
                Long parentId = task.getParentTask().getId();
                Task parent = taskRepository.findById(parentId).orElse(null);
                if (parent == null) {
                    return ResponseEntity.badRequest().body("Родительское поручение не найдено");
                }
                // проверка, что текущий пользователь - исполнитель родительского поручения
                if (!parent.getAssignee().getId().equals(currentUser.getId())) {
                    return ResponseEntity.badRequest().body("Нельзя создавать вложенное поручение к чужому поручению");
                }

                // === ПЕРЕАДРЕСАЦИЯ: блокируем родительское поручение ===
                if (parent.getStatus() == TaskStatus.NEW || parent.getStatus() == TaskStatus.IN_PROGRESS) {
                    parent.setStatus(TaskStatus.REASSIGNED);
                    parent.setReassignedToId(assigneeId);
                    parent.setReassignedAt(LocalDateTime.now());
                    parent.setReassignComment("Переадресовано через создание вложенного поручения");
                    taskRepository.save(parent);
                }

                task.setParentTask(parent);
            }

            task.setCreator(currentUser);
            task.setAssignee(assignee);
            task.setCreatedAt(LocalDateTime.now());
            task.setStatus(TaskStatus.NEW);

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Поручение успешно создано");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }

    // создать поручение с файлом
    @PostMapping("/api/tasks/with-file")
    @ResponseBody
    public ResponseEntity<String> createTaskWithFile(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("assigneeId") Long assigneeId,
            @RequestParam(value = "deadline", required = false) String deadline,
            @RequestParam(value = "parentTask.id", required = false) Long parentTaskId,
            @RequestParam(value = "priority", required = false) String priority,
            @RequestParam(value = "file", required = false) MultipartFile file) {

        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }

            Integer assigneeIntegerId = assigneeId.intValue();
            User assignee = userRepository.findById(assigneeIntegerId).orElse(null);
            if (assignee == null) {
                return ResponseEntity.badRequest().body("Исполнитель не найден");
            }

            // проверка отдела
            if (!currentUser.getDepartment().equals(assignee.getDepartment())) {
                return ResponseEntity.badRequest().body("Нельзя давать поручения в другой отдел");
            }

            // проверка на самого себя
            if (currentUser.getId().equals(assignee.getId())) {
                return ResponseEntity.badRequest().body("Нельзя дать поручение самому себе");
            }

            Task task = new Task();
            task.setTitle(title);
            task.setDescription(description);
            task.setCreator(currentUser);
            task.setAssignee(assignee);
            task.setCreatedAt(LocalDateTime.now());
            task.setStatus(TaskStatus.NEW);

            // добавляем приоритет
            if (priority != null) {
                switch(priority) {
                    case "LOW": task.setPriority(TaskPriority.LOW); break;
                    case "HIGH": task.setPriority(TaskPriority.HIGH); break;
                    case "URGENT": task.setPriority(TaskPriority.URGENT); break;
                    default: task.setPriority(TaskPriority.MEDIUM);
                }
            }

            // добавляем файл если есть
            if (file != null && !file.isEmpty()) {
                String fileName = fileStorageService.storeFile(file);
                task.setFileName(fileName);
                task.setFilePath("/uploads/" + fileName);
            }

            // добавляем родительское поручение
            if (parentTaskId != null) {
                Task parent = taskRepository.findById(parentTaskId).orElse(null);
                if (parent == null) {
                    return ResponseEntity.badRequest().body("Родительское поручение не найдено");
                }
                if (!parent.getAssignee().getId().equals(currentUser.getId())) {
                    return ResponseEntity.badRequest().body("Нельзя создавать вложенное поручение к чужому поручению");
                }

                // === ПЕРЕАДРЕСАЦИЯ: блокируем родительское поручение ===
                if (parent.getStatus() == TaskStatus.NEW || parent.getStatus() == TaskStatus.IN_PROGRESS) {
                    parent.setStatus(TaskStatus.REASSIGNED);
                    parent.setReassignedToId(assigneeIntegerId);
                    parent.setReassignedAt(LocalDateTime.now());
                    parent.setReassignComment("Переадресовано через создание вложенного поручения");
                    taskRepository.save(parent);
                }

                task.setParentTask(parent);
            }

            // добавляем срок
            if (deadline != null && !deadline.isEmpty()) {
                task.setDueDate(LocalDateTime.parse(deadline + ":00"));
            }

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Поручение успешно создано с файлом");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }

    // обновить статус поручения
    @PostMapping("/api/tasks/{id}/status")
    @ResponseBody
    public ResponseEntity<String> updateTaskStatus(@PathVariable Long id,
                                                   @RequestParam TaskStatus status) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }

            Task task = taskRepository.findById(id).orElse(null);
            if (task == null) {
                return ResponseEntity.notFound().build();
            }

            // проверка, что пользователь - исполнитель
            if (!task.getAssignee().getId().equals(currentUser.getId())) {
                return ResponseEntity.status(403).body("Нет прав для изменения статуса");
            }

            // === ЗАПРЕТ для переадресованных поручений ===
            if (task.getStatus() == TaskStatus.REASSIGNED) {
                return ResponseEntity.badRequest().body("Нельзя изменить статус переадресованного поручения");
            }

            // === ИСПРАВЛЕНИЕ: если уже IN_PROGRESS и просят IN_PROGRESS - возвращаем успех ===
            if (task.getStatus() == TaskStatus.IN_PROGRESS && status == TaskStatus.IN_PROGRESS) {
                return ResponseEntity.ok("SUCCESS:Поручение уже в работе");
            }

            // логика смены статуса
            if (task.getStatus() == TaskStatus.NEW && status == TaskStatus.IN_PROGRESS) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            } else if (task.getStatus() == TaskStatus.IN_PROGRESS && status == TaskStatus.COMPLETED) {
                task.setStatus(TaskStatus.COMPLETED);
                task.setCompletedAt(LocalDateTime.now());
            } else {
                return ResponseEntity.badRequest().body("Нельзя перейти из " + task.getStatus() + " в " + status);
            }

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Статус поручения изменён");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }

    // выполнить поручение с комментарием
    @PostMapping("/api/tasks/{id}/complete")
    @ResponseBody
    public ResponseEntity<String> completeTask(@PathVariable Long id,
                                               @RequestParam(required = false) String comment) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }

            Task task = taskRepository.findById(id).orElse(null);
            if (task == null) {
                return ResponseEntity.notFound().build();
            }

            if (!task.getAssignee().getId().equals(currentUser.getId())) {
                return ResponseEntity.status(403).body("Только исполнитель может выполнить поручение");
            }

            // === ЗАПРЕТ для переадресованных поручений ===
            if (task.getStatus() == TaskStatus.REASSIGNED) {
                return ResponseEntity.badRequest().body("Нельзя выполнить переадресованное поручение");
            }

            if (task.getStatus() != TaskStatus.IN_PROGRESS && task.getStatus() != TaskStatus.NEW) {
                return ResponseEntity.badRequest().body("Можно выполнить только поручения в статусе 'В работе' или 'Новое'");
            }

            task.setStatus(TaskStatus.COMPLETED);
            task.setCompletedAt(LocalDateTime.now());
            task.setCompletionComment(comment);

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Поручение выполнено");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }
}