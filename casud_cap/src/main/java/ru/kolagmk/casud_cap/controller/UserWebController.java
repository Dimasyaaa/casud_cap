package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;
import ru.kolagmk.casud_cap.utils.SecurityUtils;
import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.repository.TaskRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * контроллер для пользователя и его возможностей
 * эндпоинты для:
 * отображения дашборда юзера с статой
 * просмотра доков, ожидающих подписи
 * истории ознакомлений с доками
 */

@Controller
@RequestMapping("/user")
public class UserWebController {

    //репозитории

    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaskRepository taskRepository;

    // личный кабинет пользователя
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        model.addAttribute("currentUser", currentUser);

        // документы на подпись
        List<DocumentAssignment> pendingAssignments =
                assignmentRepository.findByUserAndIsAcknowledgedFalse(currentUser);
        model.addAttribute("pendingCount", pendingAssignments.size());
        model.addAttribute("pendingAssignments", pendingAssignments);

        // статистика по поручениям для пользователя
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

        // последние 3 поручения для отображения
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
    public String pendingDocuments(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("currentPage", "dashboard");

        List<DocumentAssignment> pendingAssignments =
                assignmentRepository.findByUserAndIsAcknowledgedFalse(currentUser);

        model.addAttribute("assignments", pendingAssignments);

        return "user/pending";
    }

    // история ознакомлений
    @GetMapping("/history")
    public String history(Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        model.addAttribute("currentUser", currentUser);

        List<Acknowledgement> history = acknowledgementRepository.findByUser(currentUser);

        model.addAttribute("history", history);

        return "user/history";
    }

    // страница подтверждения документа
    @GetMapping("/acknowledge/{assignmentId}")
    public String acknowledgePage(@PathVariable Long assignmentId, Model model) {
        User currentUser = SecurityUtils.getCurrentUser();
        if (currentUser == null) {
            return "redirect:/";
        }

        model.addAttribute("currentUser", currentUser);

        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);

        if (assignment == null) {
            return "redirect:/user/pending";
        }

        model.addAttribute("assignment", assignment);

        return "user/acknowledge";
    }

    // подтверждение документа
    @PostMapping("/acknowledge/{assignmentId}")
    public String acknowledge(@PathVariable Long assignmentId,
                              @RequestParam(required = false) String notes) {

        User currentUser = SecurityUtils.getCurrentUser();
        DocumentAssignment assignment = assignmentRepository.findById(assignmentId).orElse(null);

        if (currentUser == null || assignment == null || assignment.isAcknowledged()) {
            return "redirect:/user/pending";
        }

        // подтвердить назначение
        assignment.setAcknowledged(true);
        assignment.setAcknowledgedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        // создание записи в истории
        Acknowledgement acknowledgement = new Acknowledgement(assignment, currentUser, notes);
        acknowledgementRepository.save(acknowledgement);

        return "redirect:/user/history";
    }
}