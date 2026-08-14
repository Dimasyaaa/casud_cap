/**
 * метод конфигурации - настраивает цепочку фильтров безопасности
 * последовательность фильтров через которые проходят все запросы
 */
package ru.kolagmk.casud_cap.config;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.HiddenHttpMethodFilter;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity  // spring security
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Autowired
    @Lazy
    private CustomAuthenticationProvider authenticationProvider;

    @Autowired
    private CustomAuthenticationSuccessHandler successHandler;

    // все фильтры безопасности
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // кросс-доменные запросы (для AJAX/fetch)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                //правила:
                .authorizeHttpRequests(authz -> authz
                        // доступны без входа
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        .requestMatchers("/login", "/login/pass").permitAll()
                        .requestMatchers("/api/reader/**").permitAll()

                        // требуют аутентификации
                        .requestMatchers("/api/admin/files/download/**").authenticated()
                        .requestMatchers("/api/admin/files/view/**").authenticated()
                        .requestMatchers("/api/user/files/view/**").authenticated()

                        // Админ
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/web/documents/upload").hasRole("ADMIN")

                        // требуют просто быть аутентифицированным
                        .anyRequest().authenticated()
                )
                // настройки формы входа:
                .formLogin(form -> form
                        .loginPage("/login")           // страницы входа
                        .permitAll()                   // страница входа всем
                        .usernameParameter("username") // логин в форме
                        .passwordParameter("password") // пароль в форме
                        .successHandler(successHandler) // обработчик успешного входа
                        .failureUrl("/login?error=true") // редирект при ошибке
                )
                // настройки формы выхода:
                .logout(logout -> logout
                        .logoutUrl("/logout")              // url для выхода
                        .logoutSuccessUrl("/login/pass")   // куда редиректить после выхода
                        .invalidateHttpSession(true)       // уничтожить сессию
                        .deleteCookies("JSESSIONID") // удалить cookie сессии
                        .permitAll()
                )
                .authenticationProvider(authenticationProvider)
                .headers(headers -> headers
                        .frameOptions(frameOptions -> frameOptions.disable())
                )
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                );

        return http.build();
    }

    // фильтр для поддержки http методов через html формы
    @Bean
    public HiddenHttpMethodFilter hiddenHttpMethodFilter() {
        return new HiddenHttpMethodFilter();
    }

    // Настройки cors
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:8080"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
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