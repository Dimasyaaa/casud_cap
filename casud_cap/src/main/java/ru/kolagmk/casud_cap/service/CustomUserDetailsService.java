package ru.kolagmk.casud_cap.service;

import ru.kolagmk.casud_cap.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * сервис для загрузки данных пользователя в spring Security
 * интерфейс UserDetailsService для интеграции с аутентификацией Spring Security.
 */

@Service
public class CustomUserDetailsService implements UserDetailsService {

    // репозиторий для работы с юзерами в бд
    @Autowired
    private UserRepository userRepository;

    /**
     * обязательный метод интерфейса userdetailsservice
     * spring security вызывает его когда пользователь пытается войти
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // ищем пользователя в базе по логину
        return userRepository.findByUsername(username)
                // если не нашли - выбрасываем исключение
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + username));
        // если нашли - возвращаем пользователя
    }
}