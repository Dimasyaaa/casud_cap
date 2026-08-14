package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.TaskRepository;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * контроллер для управления поручениями юзером
 * эндпоинты для:
 * просмотра списка поручений (созданных и назначенных)
 * детального просмотра поручения с подзадачами
 * создания новых поручений и вложенных подзадач
 * формы выполнения поручений
 */

@Controller
@RequestMapping("/user/tasks")
public class UserTaskController {

    //репозитории

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private UserRepository userRepository;

    // список поручений для текущего пользователя
    @GetMapping
    public String listTasks(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        // поручения, которые пользователь создал
        List<Task> createdTasks = taskRepository.findByCreator(currentUser);
        // поручения, которые назначены пользователю
        List<Task> assignedTasks = taskRepository.findByAssignee(currentUser);

        model.addAttribute("createdTasks", createdTasks);
        model.addAttribute("assignedTasks", assignedTasks);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "tasks");

        return "user/tasks";
    }

    // просмотр деталей поручения
    @GetMapping("/{id}")
    public String viewTask(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        Task task = taskRepository.findByIdFetchSubTasks(id)
                .orElse(null);
        if (task == null) {
            return "redirect:/user/tasks";
        }

        if (!task.getCreator().getId().equals(currentUser.getId()) &&
                !task.getAssignee().getId().equals(currentUser.getId())) {
            return "redirect:/user/tasks";
        }

        model.addAttribute("task", task);
        model.addAttribute("subTasks", task.getSubTasks());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "tasks");

        return "user/task-view";
    }


    // форма создания поручения для пользователя
    @GetMapping("/create")
    public String createForm(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        // показываем только пользователей из того же отдела
        List<User> users = userRepository.findByDepartment(currentUser.getDepartment());
        // убираем текущего пользователя из списка (нельзя создать поручение самому себе)
        users.removeIf(u -> u.getId().equals(currentUser.getId()));

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", users);
        model.addAttribute("task", new Task());
        model.addAttribute("currentPage", "tasks");

        return "user/task-form";
    }

    // создание вложенного поручения
    @GetMapping("/create-subtask/{parentId}")
    public String createSubtaskForm(@PathVariable Long parentId, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        Task parentTask = taskRepository.findById(parentId).orElse(null);
        if (parentTask == null) {
            return "redirect:/user/tasks";
        }

        // проверяем, что пользователь имеет доступ к родительскому поручению
        if (!parentTask.getAssignee().getId().equals(currentUser.getId())) {
            return "redirect:/user/tasks";
        }

        // показываем только пользователей из того же отдела
        List<User> users = userRepository.findByDepartment(currentUser.getDepartment());
        users.removeIf(u -> u.getId().equals(currentUser.getId()));

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", users);
        model.addAttribute("parentTask", parentTask);
        model.addAttribute("task", new Task());
        model.addAttribute("currentPage", "tasks");

        return "user/task-form";
    }

    // форма для выполнения поручения
    @GetMapping("/{id}/complete")
    public String completeForm(@PathVariable Long id, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        Task task = taskRepository.findById(id).orElse(null);
        if (task == null || !task.getAssignee().getId().equals(currentUser.getId())) {
            return "redirect:/user/tasks";
        }

        // проверяем, что поручение в статусе "В работе" или "Новое"
        if (task.getStatus() != TaskStatus.IN_PROGRESS && task.getStatus() != TaskStatus.NEW) {
            return "redirect:/user/tasks";
        }

        model.addAttribute("task", task);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "tasks");

        return "user/task-complete";
    }
}