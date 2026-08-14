package ru.kolagmk.casud_cap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.repository.UserRepository;

@EnableCaching
@SpringBootApplication
public class CasudCapApplication {

    public static void main(String[] args) {
        SpringApplication.run(CasudCapApplication.class, args);
    }

    @Bean
    public CommandLineRunner initAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // Проверяем, есть ли уже администратор в базе
            if (userRepository.findByUsername("admin").isEmpty()) {
                // Создаём администратора с хешированным паролем
                User admin = new User(
                        "admin",
                        "Главный Администратор",
                        "admin@cap.ru",
                        passwordEncoder.encode("admin123"),
                        Role.ROLE_ADMIN,
                        "IT",
                        "Служба эксплуатации"
                );
                userRepository.save(admin);
                System.out.println("========================================");
                System.out.println("  АДМИНИСТРАТОР УСПЕШНО СОЗДАН!");
                System.out.println("  Логин: admin");
                System.out.println("  Пароль: admin123");
                System.out.println("  Роль: Администратор");
                System.out.println("========================================");
            } else {
                System.out.println("========================================");
                System.out.println("  СИСТЕМА ОЗНАКОМЛЕНИЯ С ДОКУМЕНТАМИ");
                System.out.println("  Администратор уже существует");
                System.out.println("  Логин: admin");
                System.out.println("  Пароль: admin123");
                System.out.println("========================================");
            }

            System.out.println();
            System.out.println("  ДОСТУП К СИСТЕМЕ:");
            System.out.println("  Вход через пропуск: http://localhost:8080/login/pass");
            System.out.println("  Стандартный вход: http://localhost:8080/login");
            System.out.println("========================================");
        };
    }
}