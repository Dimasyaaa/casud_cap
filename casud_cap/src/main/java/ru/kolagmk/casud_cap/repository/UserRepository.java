/**
 * репозиторий для работы с юзерами
 */
package ru.kolagmk.casud_cap.repository;

import ru.kolagmk.casud_cap.model.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User,Integer>{
    //найти по имени
    Optional<User> findByUsername(String username);

    //найти по почте
    Optional<User> findByEmail(String email);

    //найти по отделу
    List<User> findByDepartment(String department);

    //проверка на существование юзера
    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
