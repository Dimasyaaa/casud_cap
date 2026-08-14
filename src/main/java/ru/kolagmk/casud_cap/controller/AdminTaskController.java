package ru.kolagmk.casud_cap.controller;

import org.springframework.web.bind.annotation.*;
import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.service.CacheService;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import java.util.ArrayList;
import java.util.List;

/**
 * контроллер для управления поручениями в админе
 * веб‑интерфейсы для:
 * просмотра
 * создания
 * редактирования
 * выполнения поручений.
 */
@Controller
@RequestMapping("/admin/tasks")
public class AdminTaskController {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    // Сервис для управления кэшем
    @Autowired
    private CacheService cacheService;

    // Список поручений с поддержкой фильтрации по текущему админу
    @GetMapping
    public String listTasks(
            Model model,
            @RequestParam(value = "showAll", defaultValue = "false") boolean showAll) {

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("showAll", showAll);

        List<Task> tasks;
        if (showAll) {
            // Показываем все поручения системы
            tasks = taskRepository.findAll();
        } else {
            // Показываем только поручения текущего админа:
            // Созданные им ИЛИ назначенные ему
            List<Task> createdTasks = taskRepository.findByCreator(currentUser);
            List<Task> assignedTasks = taskRepository.findByAssignee(currentUser);

            // Объединяем списки без дубликатов
            tasks = new ArrayList<>();
            tasks.addAll(createdTasks);
            for (Task task : assignedTasks) {
                if (!tasks.contains(task)) {
                    tasks.add(task);
                }
            }
        }
        model.addAttribute("tasks", tasks);

        return "admin/tasks";
    }

    // Форма создания поручения
    @GetMapping("/create")
    public String createForm(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("task", new Task());
        return "admin/task-form";
    }

    // Форма редактирования поручения
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        Task task = taskRepository.findById(id).orElse(null);

        if (task == null) {
            return "redirect:/admin/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("task", task);

        if (task.getParentTask() != null) {
            model.addAttribute("parentTask", task.getParentTask());
        }

        return "admin/task-form";
    }

    // Форма создания вложенного поручения
    @GetMapping("/create-subtask/{parentId}")
    public String createSubtaskForm(@PathVariable Long parentId, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        Task parentTask = taskRepository.findById(parentId).orElse(null);

        if (parentTask == null) {
            return "redirect:/admin/tasks";
        }

        Task subtask = new Task();
        subtask.setTitle("Вложенное: " + parentTask.getTitle());
        subtask.setDescription(parentTask.getDescription());

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("parentTask", parentTask);
        model.addAttribute("task", subtask);
        model.addAttribute("isSubtask", true);
        return "admin/task-form";
    }

    // Детальное представление поручения
    @GetMapping("/view/{id}")
    public String viewTask(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        Task task = taskRepository.findByIdFetchSubTasks(id).orElse(null);

        if (task == null) {
            return "redirect:/admin/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("task", task);
        model.addAttribute("subTasks", task.getSubTasks());
        return "admin/task-view";
    }

    // Форма для выполнения поручения
    @GetMapping("/{id}/complete")
    public String completeForm(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        Task task = taskRepository.findById(id).orElse(null);

        if (task == null) {
            return "redirect:/admin/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("task", task);
        return "admin/task-complete";
    }
}