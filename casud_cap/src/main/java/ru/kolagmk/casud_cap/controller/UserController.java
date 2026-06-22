package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.*;
import ru.kolagmk.casud_cap.repository.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * контроллер для юзеров и их операций с доками:
 * просмотр доков на подпись (ожидающих подтверждения)
 * просмотр истории подписанных доков
 * подпись дока
 */

@RestController
@RequestMapping("/api/user")
public class UserController {

    //репозитории
    @Autowired
    private DocumentAssignmentRepository assignmentRepository;

    @Autowired
    private AcknowledgementRepository acknowledgementRepository;

    @Autowired
    private UserRepository userRepository;

    private Integer getCurrentId() {
        return 2; // временное решение(kornilov)
    }

    // доки на подпись
    @GetMapping("/pending")
    public List<DocumentAssignment> getPending() {
        User user = userRepository.findById(getCurrentId()).orElse(null);
        if (user == null) {
            return List.of();
        }
        return assignmentRepository.findByUserAndIsAcknowledgedFalse(user);
    }

    // история подписи доков
    @GetMapping("/history")
    public List<Acknowledgement> getHistory() {
        User user = userRepository.findById(getCurrentId()).orElse(null);
        if (user == null) {
            return List.of();
        }
        return acknowledgementRepository.findByUser(user);
    }

    // подпись дока
    @PostMapping("/acknowledge/{assignmentId}")
    public ResponseEntity<String> acknowledge(@PathVariable Long assignmentId) {

        Optional<DocumentAssignment> assignmentOpt = assignmentRepository.findById(assignmentId);
        if (assignmentOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        DocumentAssignment assignment = assignmentOpt.get();
        if (assignment.isAcknowledged()) {
            return ResponseEntity.badRequest().body("Документ уже подписан");
        }

        User currentUser = userRepository.findById(getCurrentId()).orElse(null);
        if (currentUser == null || !assignment.getUser().getId().equals(getCurrentId())) {
            return ResponseEntity.badRequest().body("Не ваш документ!");
        }

        // подпись
        assignment.setAcknowledged(true);
        assignment.setAcknowledgedAt(LocalDateTime.now());
        assignmentRepository.save(assignment);

        // сохр истории
        Acknowledgement ack = new Acknowledgement(assignment, currentUser);
        acknowledgementRepository.save(ack);

        return ResponseEntity.ok("Документ успешно подписан!!!");
    }
}
