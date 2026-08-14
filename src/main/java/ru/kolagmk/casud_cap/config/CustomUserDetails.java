package ru.kolagmk.casud_cap.config;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import ru.kolagmk.casud_cap.model.User;

import java.util.Collection;
import java.util.Collections;

/**
 * Кастомный UserDetails, который содержит нашего User entity
 */
public class CustomUserDetails implements UserDetails {

    // сущность user
    private final User user;

    public CustomUserDetails(User user) {
        this.user = user;
    }

    // получение пользователя
    public User getUser() {
        return user;
    }

    // роли пользователя для Spring Security
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority(user.getRole().name()));
    }

    // хэш пароль из БД
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    // логин пользователя
    @Override
    public String getUsername() {
        return user.getUsername();
    }

    // аккаунт не истекает
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    // аккаунт не заблокирован
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    // пароль не истекает
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    // аккаунт активен
    @Override
    public boolean isEnabled() {
        return true;
    }
}