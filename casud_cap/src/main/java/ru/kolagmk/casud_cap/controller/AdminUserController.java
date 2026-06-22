package ru.kolagmk.casud_cap.controller;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

/**
 * контроллер для управления юзерами в админе
 * эндпоинты для CRUD‑операций с юзерами
 */

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    //репозитории

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // все пользователи(только для админов)
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // пользователь по id(админ)
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<User> getUserById(@PathVariable Integer id) {
        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // создать нового пользователя(админ)
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<User> createUser(@RequestBody User user) {
        try {
            // проверка, что логин и email уникальны
            if (userRepository.existsByUsername(user.getUsername())) {
                return ResponseEntity.badRequest().build();
            }
            if (userRepository.existsByEmail(user.getEmail())) {
                return ResponseEntity.badRequest().build();
            }

            // хешируем пароль перед сохранением
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            User savedUser = userRepository.save(user);
            return ResponseEntity.ok(savedUser);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // обновить пользователя(админ)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<User> updateUser(@PathVariable Integer id, @RequestBody User updateUser) {
        return userRepository.findById(id).map(user -> {
            user.setFullName(updateUser.getFullName());
            user.setEmail(updateUser.getEmail());
            user.setRole(updateUser.getRole());
            user.setDepartment(updateUser.getDepartment());
            // пароль не обновляем при редактировании
            User updatedUser = userRepository.save(user);
            return ResponseEntity.ok(updatedUser);
        }).orElse(ResponseEntity.notFound().build());
    }

    // удаление пользователя (каскадное удаление через JPA)
    @DeleteMapping("/{id}")
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        try {
            // запрет удалять главного админа
            if (id.equals(1)) {
                return ResponseEntity.badRequest().build();
            }

            if (userRepository.existsById(id)) {
                // каскадное удаление автоматическое (CascadeType.ALL)
                userRepository.deleteById(id);
                return ResponseEntity.noContent().build();
            }
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}