package ru.kolagmk.casud_cap.service;

import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.repository.UserRepository;
import ru.kolagmk.casud_cap.config.CustomUserDetails;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // ищем пользователя по логину ИЛИ по номеру пропуска
        User user = userRepository.findByUsername(username)
                .orElseGet(() -> userRepository.findByKdtn(username).orElse(null));

        if (user == null) {
            throw new UsernameNotFoundException("Пользователь не найден: " + username);
        }

        // возвращаем наш кастомный UserDetails с User entity внутри
        return new CustomUserDetails(user);
    }
}