package ru.kolagmk.casud_cap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Role;
import ru.kolagmk.casud_cap.repository.UserRepository;

@SpringBootApplication
public class CasudCapApplication {

    public static void main(String[] args) {
        SpringApplication.run(CasudCapApplication.class, args);
    }

    @Bean
    public CommandLineRunner testData(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {

            // проверяем, есть ли уже админ в базе
            if (userRepository.findByUsername("admin").isEmpty()) {
                // создаём админа с хешированным паролем
                User admin = new User(
                        "admin",
                        "Главный Администратор",
                        "admin@cap.ru",
                        passwordEncoder.encode("admin123"),
                        Role.ROLE_ADMIN,
                        "IT"
                );
                userRepository.save(admin);
                System.out.println("создан администратор: логин 'admin', пароль 'admin123', отдел 'IT'");
            } else {
                System.out.println("администратор уже существует");
            }

            System.out.println("страница входа: http://localhost:8080/login");
        };
    }
}