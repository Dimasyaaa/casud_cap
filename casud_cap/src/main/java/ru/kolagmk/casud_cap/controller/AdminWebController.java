package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

/**
 * контроллер для админа.
 * эндпоинты для отображения страниц:
 * панели управления
 * управления пользователями, документами, назначениями, поручениями и отчётами.
 */

@Controller
@RequestMapping("/admin")
public class AdminWebController {

    //репозитории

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

    // проверка авторизации через Spring Security
    private boolean checkAuth() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.isAuthenticated() &&
                auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    // главная админа
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        // общая статистика
        long totalUsers = userRepository.count();
        long totalDocs = documentRepository.count();
        long totalAssignments = assignmentRepository.count();
        long acknowledged = assignmentRepository.findAll()
                .stream().filter(DocumentAssignment::isAcknowledged).count();

        // статистика по поручениям для текущего админа
        List<Task> myCreatedTasks = taskRepository.findByCreator(currentUser);
        List<Task> myAssignedTasks = taskRepository.findByAssignee(currentUser);

        long myCreatedTasksCount = myCreatedTasks.size();
        long myAssignedTasksCount = myAssignedTasks.size();
        long myCompletedTasks = myAssignedTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
        long myInProgressTasks = myAssignedTasks.stream()
                .filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalDocuments", totalDocs);
        model.addAttribute("totalAssignments", totalAssignments);
        model.addAttribute("acknowledged", acknowledged);
        model.addAttribute("pending", totalAssignments - acknowledged);

        model.addAttribute("myCreatedTasksCount", myCreatedTasksCount);
        model.addAttribute("myAssignedTasksCount", myAssignedTasksCount);
        model.addAttribute("myCompletedTasks", myCompletedTasks);
        model.addAttribute("myInProgressTasks", myInProgressTasks);

        return "admin/dashboard";
    }

    // управление юзерами
    @GetMapping("/users")
    public String usersList(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", userRepository.findAll());

        return "admin/users";
    }

    //создание юзеров
    @GetMapping("/users/create")
    public String createUserForm(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("user", new User());
        return "admin/user-form";
    }

    //обращение к юзерам
    @GetMapping("/users/edit/{id}")
    public String editUserForm(@PathVariable Integer id, Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        User user = userRepository.findById(id).orElse(null);
        model.addAttribute("user", user);
        return "admin/user-form";
    }

    // управление доками
    @GetMapping("/documents")
    public String documentsList(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("documents", documentRepository.findAll());

        return "admin/documents";
    }

    @GetMapping("/documents/edit/{id}")
    public String editDocumentForm(@PathVariable Integer id, Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);

        Document document = documentRepository.findById(id).orElse(null);
        model.addAttribute("document", document);
        model.addAttribute("users", userRepository.findAll());
        return "admin/document-form";
    }

    // назначение доков
    @GetMapping("/assignments")
    public String assignmentsList(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("assignments", assignmentRepository.findAll());

        return "admin/assignments";
    }

    //создание назначения
    @GetMapping("/assignments/create")
    public String createAssignmentForm(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        User currentUser = SecurityUtils.getCurrentUser();
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("documents", documentRepository.findAll());

        return "admin/assignment-form";
    }

    // отчеты
    @GetMapping("/reports")
    public String reportsPage(Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        try {
            User currentUser = SecurityUtils.getCurrentUser();
            model.addAttribute("currentUser", currentUser);

            model.addAttribute("totalUsers", userRepository.count());
            model.addAttribute("totalDocuments", documentRepository.count());

            List<Document> documents = documentRepository.findAll();
            Map<Integer, Integer> assignmentCounts = new HashMap<>();
            Map<Integer, Integer> confirmationCounts = new HashMap<>();

            for (Document doc : documents) {
                List<DocumentAssignment> assignments = assignmentRepository.findByDocument(doc);
                assignmentCounts.put(doc.getId(), assignments.size());

                long confirmed = assignments.stream().filter(DocumentAssignment::isAcknowledged).count();
                confirmationCounts.put(doc.getId(), (int) confirmed);
            }

            // статистика по поручениям
            List<Task> allTasks = taskRepository.findAll();
            long totalTasks = allTasks.size();
            long newTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.NEW).count();
            long inProgressTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
            long completedTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();
            long canceledTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.CANCELED).count();

            model.addAttribute("documents", documents);
            model.addAttribute("assignmentCounts", assignmentCounts);
            model.addAttribute("confirmationCounts", confirmationCounts);

            model.addAttribute("totalTasks", totalTasks);
            model.addAttribute("newTasks", newTasks);
            model.addAttribute("inProgressTasks", inProgressTasks);
            model.addAttribute("completedTasks", completedTasks);
            model.addAttribute("canceledTasks", canceledTasks);

            return "admin/reports";
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "Ошибка загрузки отчётов: " + e.getMessage());
            return "error";
        }
    }

    @GetMapping("/reports/document/{id}")
    public String documentReport(@PathVariable Integer id, Model model) {
        if (!checkAuth()) {
            return "redirect:/";
        }

        try {
            User currentUser = SecurityUtils.getCurrentUser();
            model.addAttribute("currentUser", currentUser);

            Document document = documentRepository.findById(id).orElse(null);
            if (document == null) {
                model.addAttribute("error", "Документ не найден");
                return "error";
            }

            model.addAttribute("document", document);

            List<DocumentAssignment> assignments = assignmentRepository.findByDocument(document);

            List<Map<String, Object>> assignmentDetails = new ArrayList<>();
            for (DocumentAssignment assignment : assignments) {
                Map<String, Object> detail = new HashMap<>();
                detail.put("id", assignment.getId());
                detail.put("userName", assignment.getUser().getFullName());
                detail.put("userEmail", assignment.getUser().getEmail());
                detail.put("assignedAt", assignment.getAssignedAt());
                detail.put("acknowledged", assignment.isAcknowledged());

                if (assignment.isAcknowledged()) {
                    detail.put("acknowledgedAt", assignment.getAcknowledgedAt());
                    List<Acknowledgement> acknowledgements = acknowledgementRepository.findByAssignment(assignment);
                    if (!acknowledgements.isEmpty()) {
                        detail.put("notes", acknowledgements.get(0).getNotes());
                    } else {
                        detail.put("notes", null);
                    }
                } else {
                    detail.put("acknowledgedAt", null);
                    detail.put("notes", null);
                }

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
}