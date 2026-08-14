package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.TaskPriority;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.FileStorageService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Контроллер для управления поручениями
 * api‑эндпоинты для:
 * создания
 * обновления
 * удаления
 * управления статусами поручений
 */

@RestController
@RequestMapping("/api/admin/tasks")
public class AdminTaskApiController {

    //репозитории
    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FileStorageService fileStorageService;

    // поручение без прикреплённого файла (через JSON).
    @PostMapping(consumes = "application/json")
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
                return ResponseEntity.badRequest().body("Исполнитель не найден!");
            }

            // проверка отдела (админ может создавать поручения в любой отдел)
            if (!currentUser.getRole().equals(Role.ROLE_ADMIN)) {
                if (!currentUser.getDepartment().equals(assignee.getDepartment())) {
                    return ResponseEntity.badRequest().body("Нельзя давать поручения в другой отдел!!!");
                }
            }

            // проверка на самого себя (админ может создавать поручения сам себе)
            if (!currentUser.getRole().equals(Role.ROLE_ADMIN)) {
                if (currentUser.getId().equals(assignee.getId())) {
                    return ResponseEntity.badRequest().body("Нельзя дать поручение самому себе!");
                }
            }

            // проверка родительского поручения
            if (task.getParentTask() != null && task.getParentTask().getId() != null) {
                Long parentId = task.getParentTask().getId();
                Task parent = taskRepository.findById(parentId).orElse(null);
                if (parent == null) {
                    return ResponseEntity.badRequest().body("Родительское поручение не найдено!!!");
                }

                // ПЕРЕАДРЕСАЦИЯ: если создается вложенное поручение, блокируем родительское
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
            return ResponseEntity.badRequest().body("Ошибка создания поручения: " + e.getMessage());
        }
    }

    // поручение с прикреплённым файлом (через multipart/form-data).
    @PostMapping(consumes = "multipart/form-data")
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
                return ResponseEntity.badRequest().body("Исполнитель не найден!");
            }

            // проверка отдела (админ может создавать поручения в любой отдел)
            if (!currentUser.getRole().equals(Role.ROLE_ADMIN)) {
                if (!currentUser.getDepartment().equals(assignee.getDepartment())) {
                    return ResponseEntity.badRequest().body("Нельзя давать поручения в другой отдел!!!");
                }
            }

            // проверка на самого себя (админ может создавать поручения сам себе)
            if (!currentUser.getRole().equals(Role.ROLE_ADMIN)) {
                if (currentUser.getId().equals(assignee.getId())) {
                    return ResponseEntity.badRequest().body("Нельзя дать поручение самому себе!");
                }
            }

            Task task = new Task();
            task.setTitle(title);
            task.setDescription(description);
            task.setCreator(currentUser);
            task.setAssignee(assignee);
            task.setCreatedAt(LocalDateTime.now());
            task.setStatus(TaskStatus.NEW);

            // приоритет таски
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
                    return ResponseEntity.badRequest().body("Родительское поручение не найдено!");
                }

                // ПЕРЕАДРЕСАЦИЯ: если создается вложенное поручение, блокируем родительское
                if (parent.getStatus() == TaskStatus.NEW || parent.getStatus() == TaskStatus.IN_PROGRESS) {
                    parent.setStatus(TaskStatus.REASSIGNED);
                    parent.setReassignedToId(assigneeIntegerId);
                    parent.setReassignedAt(LocalDateTime.now());
                    parent.setReassignComment("Переадресовано через создание вложенного поручения");
                    taskRepository.save(parent);
                }

                task.setParentTask(parent);
            }

            // добавляем дедлайн
            if (deadline != null && !deadline.isEmpty()) {
                task.setDueDate(LocalDateTime.parse(deadline + ":00"));
            }

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Поручение успешно создано с файлом");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка создания поручения с файлом: " + e.getMessage());
        }
    }

    //поручение с его подчинёнными задачами
    @GetMapping("/{id}")
    public ResponseEntity<Task> getTaskWithSubTasks(@PathVariable Long id) {
        Task task = taskRepository.findByIdFetchSubTasks(id)
                .orElseThrow(() -> new EntityNotFoundException("Поручение не найдено id: " + id));
        return ResponseEntity.ok(task);
    }

    // статус поручения (доступно для администратора)
    // переходы: new v in_progress, in)progress v cjmpleted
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

            // админ может менять статус любого поручения
            if (task.getStatus() == TaskStatus.NEW && status == TaskStatus.IN_PROGRESS) {
                task.setStatus(TaskStatus.IN_PROGRESS);
            } else if (task.getStatus() == TaskStatus.IN_PROGRESS && status == TaskStatus.COMPLETED) {
                task.setStatus(TaskStatus.COMPLETED);
                task.setCompletedAt(LocalDateTime.now());
            } else {
                return ResponseEntity.badRequest().body("Нельзя перейти из " + task.getStatus() + " в " + status);
            }

            taskRepository.save(task);

            // сообщение для редиректа
            return ResponseEntity.ok("SUCCESS:Статус поручения изменён");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }

    // выполнить поручение с комментарием (для админа)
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

            // админ может выполнить любое поручение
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

    // обновить поручение
    @PutMapping("/{id}")
    public ResponseEntity<String> update(@PathVariable Long id, @RequestBody Task task) {
        try {
            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser == null) {
                return ResponseEntity.status(401).body("Не авторизован");
            }

            Task existingTask = taskRepository.findById(id).orElse(null);
            if (existingTask == null) {
                return ResponseEntity.notFound().build();
            }

            // при редактировании нельзя менять название
            // можно менять только описание и срок
            existingTask.setDescription(task.getDescription());

            if (task.getDueDate() != null) {
                existingTask.setDueDate(task.getDueDate());
            }

            Task savedTask = taskRepository.save(existingTask);
            return ResponseEntity.ok("SUCCESS:Поручение обновлено");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка: " + e.getMessage());
        }
    }

    // переадресовать поручение другому пользователю
    @PostMapping("/{id}/reassign")
    public ResponseEntity<String> reassignTask
    (@PathVariable Long id,
     @RequestParam Integer newAssigneeId,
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

            // проверка статуса - можно переадресовать только NEW или IN_PROGRESS
            if (task.getStatus() != TaskStatus.NEW && task.getStatus() != TaskStatus.IN_PROGRESS) {
                return ResponseEntity.badRequest().body("Можно переадресовать только поручения в статусе 'Новое' или 'В работе'");
            }

            // проверка нового исполнителя
            User newAssignee = userRepository.findById(newAssigneeId).orElse(null);
            if (newAssignee == null) {
                return ResponseEntity.badRequest().body("Новый исполнитель не найден!");
            }

            // нельзя переадресовать тому же исполнителю
            if (task.getAssignee().getId().equals(newAssigneeId)) {
                return ResponseEntity.badRequest().body("Нельзя переадресовать тому же исполнителю");
            }

            // проверка отдела (админ может переадресовать в любой отдел)
            if (!currentUser.getRole().equals(Role.ROLE_ADMIN)) {
                if (!currentUser.getDepartment().equals(newAssignee.getDepartment())) {
                    return ResponseEntity.badRequest().body("Нельзя переадресовать в другой отдел!");
                }
            }

            // сохраняем информацию о переадресации
            task.setReassignedToId(newAssigneeId);
            task.setReassignedAt(LocalDateTime.now());
            task.setReassignComment(comment);
            task.setStatus(TaskStatus.REASSIGNED);

            taskRepository.save(task);
            return ResponseEntity.ok("SUCCESS:Поручение переадресовано");

        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Ошибка переадресации: " + e.getMessage());
        }
    }

    // удалить поручение
// удалить поручение (каскадно с подзадачами)
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<String> delete(@PathVariable Long id) {
        try {
            Optional<Task> taskOpt = taskRepository.findById(id);
            if (taskOpt.isPresent()) {
                Task task = taskOpt.get();

                // каскадно удаляем все вложенные задачи (рекурсивно)
                deleteSubTasksRecursive(id);

                // удаляем саму задачу
                taskRepository.delete(task);

                return ResponseEntity.ok("SUCCESS:Поручение успешно удалено");
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(500)
                    .body("ERROR:Ошибка при удалении поручения: " + e.getMessage());
        }
    }

    // рекурсивное удаление подзадач
    private void deleteSubTasksRecursive(Long parentId) {
        List<Task> subTasks = taskRepository.findByParentTaskId(parentId);
        for (Task subTask : subTasks) {
            // рекурсивно удаляем вложенные подзадачи
            deleteSubTasksRecursive(subTask.getId());
            taskRepository.delete(subTask);
        }
    }
}