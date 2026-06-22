package ru.kolagmk.casud_cap.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.TaskPriority;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.FileStorageService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/user/tasks")
public class UserTaskApiController {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorageService fileStorageService;

    // создать поручение без файла
    @PostMapping
    public ResponseEntity<String> create(@RequestBody Task task) {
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
    @PostMapping("/with-file")
    public ResponseEntity<String> createWithFile(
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
    @PostMapping("/{id}/status")
    public ResponseEntity<String> updateStatus(@PathVariable Long id,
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
    @PostMapping("/{id}/complete")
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