package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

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
    //репозитории

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    //список всех поручений
    @GetMapping
    public String listTasks(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        List<Task> tasks = taskRepository.findAll();
        model.addAttribute("tasks", tasks);
        model.addAttribute("currentUser", currentUser);

        return "admin/tasks";
    }

    //форма создания поручения
    @GetMapping("/create")
    public String createForm(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        List<User> users = userRepository.findAll();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", users);
        model.addAttribute("task", new Task());
        return "admin/task-form";
    }

    //форма редактирования поручения
    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        Task task = taskRepository.findById(id).orElse(null);
        if (task == null) {
            return "redirect:/admin/tasks";
        }

        List<User> users = userRepository.findAll();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", users);
        model.addAttribute("task", task);

        if (task.getParentTask() != null) {
            model.addAttribute("parentTask", task.getParentTask());
        }

        return "admin/task-form";
    }

    //форма создания вложенного поручения
    @GetMapping("/create-subtask/{parentId}")
    public String createSubtaskForm(@PathVariable Long parentId, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        Task parentTask = taskRepository.findById(parentId).orElse(null);
        if (parentTask == null) {
            return "redirect:/admin/tasks";
        }

        // создаём новое поручение на основе родительского
        Task subtask = new Task();
        subtask.setTitle("Вложенное: " + parentTask.getTitle());
        subtask.setDescription(parentTask.getDescription());

        List<User> users = userRepository.findAll();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", users);
        model.addAttribute("parentTask", parentTask);
        model.addAttribute("task", subtask);
        model.addAttribute("isSubtask", true);
        return "admin/task-form";
    }

    //детальное представление поручения с его подчинёнными задачами
    @GetMapping("/view/{id}")
    public String viewTask(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        Task task = taskRepository.findByIdFetchSubTasks(id)
                .orElse(null);
        if (task == null) {
            return "redirect:/admin/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("task", task);
        model.addAttribute("subTasks", task.getSubTasks());

        return "admin/task-view";
    }

    // форма для выполнения поручения с комментарием (для админа)
    @GetMapping("/{id}/complete")
    public String completeForm(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null || !currentUser.getRole().equals(Role.ROLE_ADMIN)) {
            return "redirect:/";
        }

        Task task = taskRepository.findById(id).orElse(null);
        if (task == null) {
            return "redirect:/admin/tasks";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("task", task);

        return "admin/task-complete";
    }
}