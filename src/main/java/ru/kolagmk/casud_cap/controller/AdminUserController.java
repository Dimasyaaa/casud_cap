package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import ru.kolagmk.casud_cap.utils.SecurityUtils;

import ru.kolagmk.casud_cap.service.CacheService;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

/**
 * контроллер для управления юзерами в админе
 * эндпоинты для CRUD‑операций с юзерами
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private UserRepository userRepository;

    // Сервис для управления кэшем
    @Autowired
    private CacheService cacheService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Получить всех пользователей
    @GetMapping
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Получить пользователя по id
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Integer id) {
        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Создать нового пользователя
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {
        try {
            if (user.getUsername() != null) {
                user.setUsername(user.getUsername().toLowerCase().trim());
            }

            if (user.getKdtn() != null) {
                user.setKdtn(user.getKdtn().trim());
                if (user.getKdtn().isEmpty()) {
                    user.setKdtn(null);
                }
            }

            if (user.getDepartment() == null || user.getDepartment().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            if (user.getPassword() == null || user.getPassword().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            if (user.getSubDepartment() == null) {
                user.setSubDepartment("");
            }

            if (userRepository.existsByUsername(user.getUsername())) {
                return ResponseEntity.badRequest().build();
            }
            if (userRepository.existsByEmail(user.getEmail())) {
                return ResponseEntity.badRequest().build();
            }
            if (user.getKdtn() != null && !user.getKdtn().trim().isEmpty()) {
                if (userRepository.existsByKdtn(user.getKdtn())) {
                    return ResponseEntity.badRequest().build();
                }
            }

            User currentUser = SecurityUtils.getCurrentUser();
            if (currentUser != null) {
                user.setCreatedBy(currentUser);
            }

            user.setPassword(passwordEncoder.encode(user.getPassword()));
            User savedUser = userRepository.save(user);

            cacheService.clearUsersAndAssignmentsCache();

            return ResponseEntity.ok(savedUser);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().build();
        }
    }

    // Обновить пользователя
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Integer id, @RequestBody User updateUser) {
        return userRepository.findById(id).map(user -> {
            user.setFullName(updateUser.getFullName());
            user.setEmail(updateUser.getEmail());
            user.setRole(updateUser.getRole());
            user.setDepartment(updateUser.getDepartment());

            if (updateUser.getSubDepartment() != null) {
                user.setSubDepartment(updateUser.getSubDepartment());
            }

            if (updateUser.getKdtn() != null) {
                String kdtn = updateUser.getKdtn().trim();
                user.setKdtn(kdtn.isEmpty() ? null : kdtn);
            } else {
                user.setKdtn(null);
            }

            if (updateUser.getPassword() != null && !updateUser.getPassword().isEmpty()) {
                user.setPassword(passwordEncoder.encode(updateUser.getPassword()));
            }

            User updatedUser = userRepository.save(user);
            cacheService.clearUsersAndAssignmentsCache();

            return ResponseEntity.ok(updatedUser);
        }).orElse(ResponseEntity.notFound().build());
    }

    // Удаление пользователя
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        try {
            if (id.equals(1)) {
                return ResponseEntity.badRequest().build();
            }

            if (userRepository.existsById(id)) {
                userRepository.deleteById(id);

                // Очищаем кэш пользователей и назначений после удаления
                cacheService.clearUsersAndAssignmentsCache();

                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}