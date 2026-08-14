/**
 * репозиторий для работы с юзерами
 */
package ru.kolagmk.casud_cap.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ru.kolagmk.casud_cap.model.User;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    // БАЗОВЫЕ МЕТОДЫ

    // Найти пользователя по логину
    Optional<User> findByUsername(String username);

    // Найти пользователя по табельному номеру (kdtn)
    Optional<User> findByKdtn(String kdtn);

    // Проверить существование пользователя по табельному номеру
    boolean existsByKdtn(String kdtn);

    // Проверить существование пользователя по логину
    boolean existsByUsername(String username);

    // Проверить существование пользователя по email
    boolean existsByEmail(String email);

    // Найти по отделу
    List<User> findByDepartment(String department);

    // Пользователи, созданные конкретным админом
    List<User> findByCreatedBy(User createdBy);

    // СОРТИРОВКА

    // Все пользователи отсортированные по ФИО С JOIN FETCH
    @Cacheable(value = "users", key = "'allUsersNotAdmin'")
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.createdBy WHERE u.role != 'ROLE_ADMIN' ORDER BY u.fullName ASC")
    List<User> findAllUsersOrderByFullNameAsc();

    // Все пользователи отсортированные по ФИО С JOIN FETCH
    @Cacheable(value = "users", key = "'allUsers'")
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.createdBy ORDER BY u.fullName ASC")
    List<User> findAllByOrderByFullNameAsc();

    // СЧЕТЧИКИ

    // Количество пользователей, созданных конкретным админом
    @Cacheable(value = "users", key = "'countCreatedBy_' + #createdBy.id")
    long countByCreatedBy(User createdBy);

    // ОПТИМИЗИРОВАННЫЕ МЕТОДЫ (JOIN FETCH)

    // Получить пользователей, созданных конкретным админом, с загруженным createdBy
    @Cacheable(value = "users", key = "'createdById_' + #createdById")
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.createdBy WHERE u.createdBy.id = :createdById ORDER BY u.fullName ASC")
    List<User> findByCreatedByIdWithDetails(@Param("createdById") Integer createdById);

    // Получить всех пользователей с загруженным createdBy
    @Cacheable(value = "users", key = "'allWithCreatedBy'")
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.createdBy ORDER BY u.fullName ASC")
    List<User> findAllWithCreatedBy();

    // Получить пользователей отдела с createdBy
    @Cacheable(value = "users", key = "'department_' + #department")
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.createdBy WHERE u.department = :department ORDER BY u.fullName ASC")
    List<User> findByDepartmentWithCreatedBy(@Param("department") String department);
}
