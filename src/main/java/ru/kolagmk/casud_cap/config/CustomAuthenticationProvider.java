package ru.kolagmk.casud_cap.config;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import ru.kolagmk.casud_cap.service.CustomUserDetailsService;

/**
 * Кастомный провайдер аутентификации для Spring Security
 * два способа входа:
 *   1) По логину + паролю (обычный вход)
 *   2) По пропуску без пароля (вход сотрудников)
 *
 * Этот класс переопределяет логику проверки пароля:
 * - если пароль введён, проверяем его через BCrypt
 * - если пароль пустой, пропускаем проверку (вход по пропуску)
 */
@Component
public class CustomAuthenticationProvider implements AuthenticationProvider {

    // Сервис для загрузки пользователя из БД по логину или номеру пропуска
    private final CustomUserDetailsService userDetailsService;

    // Кодировщик паролей (BCrypt) - используется для сравнения введённого пароля с хэшем в БД
    private final PasswordEncoder passwordEncoder;

    // Конструктор с внедрением зависимостей.
    public CustomAuthenticationProvider(CustomUserDetailsService userDetailsService,
                                        PasswordEncoder passwordEncoder) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    // метод аутентификации
    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {

        String username = authentication.getName().toLowerCase().trim();
        String password = authentication.getCredentials().toString();
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

        // Если пароль пустой - значит это вход по пропуску, проверку пропускаем
        if (password != null && !password.trim().isEmpty()) {
            // Сравниваем введённый пароль с хэшем из БД через BCrypt
            if (!passwordEncoder.matches(password, userDetails.getPassword())) {
                throw new BadCredentialsException("Неверный пароль");
            }
        }

        // Создаём токен аутентификации с CustomUserDetails в качестве principal
        return new UsernamePasswordAuthenticationToken(
                userDetails,              // principal - объект пользователя (CustomUserDetails)
                password,                 // credentials - пароль (нужен для некоторых проверок)
                userDetails.getAuthorities()  // роли (ROLE_ADMIN или ROLE_USER)
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}