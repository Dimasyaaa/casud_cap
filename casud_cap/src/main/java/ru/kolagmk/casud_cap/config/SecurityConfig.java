package ru.kolagmk.casud_cap.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import ru.kolagmk.casud_cap.service.CustomUserDetailsService;

@Configuration
@EnableWebSecurity  // spring security
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired
    private CustomUserDetailsService userDetailsService;

    /**
     * метод конфигурации - настраивает цепочку фильтров безопасности
     * последовательность фильтров через которые проходят все запросы
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // настройка правил доступа к разным url
                .authorizeHttpRequests(authz -> authz
                        .requestMatchers("/css/**", "/js/**").permitAll()
                        // страница входа всем
                        .requestMatchers("/login").permitAll()
                        // скачивания доков все
                        .requestMatchers("/api/admin/files/download/**").authenticated()
                        // api для админов
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // веб-страницы для админов
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // загрузка документов(админо)
                        .requestMatchers("/web/documents/upload").hasRole("ADMIN")
                        // url требуют авторизации
                        .anyRequest().authenticated()
                )

                // настройка формы входа
                .formLogin(form -> form
                        .loginPage("/login")  //страница входа
                        .permitAll()  // доступна всем
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .defaultSuccessUrl("/dashboard", true)  // после входа /dashboard
                        .failureUrl("/login?error=true")  // при ошибке error
                )

                // настройка выхода
                .logout(logout -> logout
                        .logoutUrl("/logout")  // url выхода
                        .logoutSuccessUrl("/login?logout")  //перенаправить после выхода
                        .invalidateHttpSession(true)  // уничтожить сессию
                        .deleteCookies("JSESSIONID")  // удалить куку сессии
                        .permitAll()
                )
                // инфа о пользователях
                .userDetailsService(userDetailsService)
                // отключаем csrf защиту (для упрощения)
                .csrf(csrf -> csrf.disable());

        return http.build();
    }

    /**
     * кодировщик паролей - нужен для шифрования паролей
     * bcrypt - алгоритм хеширования
     * 12 - сложность
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // менеджер аутентификации - управляет процессом проверки логина и пароля
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}