/**
 * репозиторий для назначений
 */
package ru.kolagmk.casud_cap.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;

@Repository
public interface DocumentAssignmentRepository extends JpaRepository<DocumentAssignment, Long> {

    // БАЗОВЫЕ МЕТОДЫ

    // Получить назначения пользователя (не подписанные)
    List<DocumentAssignment> findByUserIdAndIsAcknowledgedFalse(Integer userId);

    // Получить назначения пользователя (не подписанные, не просроченные)
    List<DocumentAssignment> findByUserIdAndIsAcknowledgedFalseAndDueDateAfter(Integer userId, java.time.LocalDateTime dueDate);

    // Получить подписанные назначения пользователя
    List<DocumentAssignment> findByUserIdAndIsAcknowledgedTrue(Integer userId);

    // Найти назначение по документу и пользователю
    Optional<DocumentAssignment> findByDocumentAndUser(Document document, User user);

    // Найти назначение по id и пользователю
    Optional<DocumentAssignment> findByIdAndUser(Integer id, User user);

    // Получить назначения админа
    List<DocumentAssignment> findByAssignedBy(User assignedBy);

    // Получить все назначения
    List<DocumentAssignment> findAll();

    // Получить назначения, отсортированные по дате (новые сверху)
    List<DocumentAssignment> findAllByOrderByAssignedAtDesc();

    // Получить назначения админа, отсортированные по дате
    List<DocumentAssignment> findByAssignedByOrderByAssignedAtDesc(User assignedBy);

    // Найти назначения по документу
    List<DocumentAssignment> findByDocument(Document document);

    // Получить назначения пользователя (не подписанные)
    List<DocumentAssignment> findByUserAndIsAcknowledgedFalse(User user);

    // Получить все назначения пользователя
    List<DocumentAssignment> findByUser(User user);

    // Удалить назначения по документу
    void deleteByDocument(Document document);

    // Удалить назначения по пользователю
    void deleteByUser(User user);

    // СЧЕТЧИКИ ДЛЯ ДАШБОРДА

    // Количество подписанных назначений
    @Cacheable(value = "assignments", key = "'countAcknowledged'")
    long countByIsAcknowledgedTrue();

    // Количество назначений админа
    @Cacheable(value = "assignments", key = "'countByAssignedBy_' + #assignedBy.id")
    long countByAssignedBy(User assignedBy);

    // Количество подписанных назначений админа
    @Cacheable(value = "assignments", key = "'countByAssignedByAcknowledged_' + #assignedBy.id")
    long countByAssignedByAndIsAcknowledgedTrue(User assignedBy);

    // МЕТОДЫ С JOIN FETCH

    // Получить назначения пользователя (не подписанные) с загруженными document и user
    @Cacheable(value = "assignments", key = "'pendingByUserId_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.user.id = :userId AND da.isAcknowledged = false")
    List<DocumentAssignment> findPendingByUserIdWithDetails(@Param("userId") Integer userId);

    // Получить назначения пользователя (не просроченные) с деталями
    @Cacheable(value = "assignments", key = "'pendingNotOverdue_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.user.id = :userId AND da.isAcknowledged = false AND (da.dueDate IS NULL OR da.dueDate >= CURRENT_TIMESTAMP)")
    List<DocumentAssignment> findPendingNotOverdueByUserIdWithDetails(@Param("userId") Integer userId);

    // Получить просроченные назначения с деталями
    @Cacheable(value = "assignments", key = "'overdue_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.user.id = :userId AND da.isAcknowledged = false AND da.dueDate < CURRENT_TIMESTAMP")
    List<DocumentAssignment> findOverdueByUserIdWithDetails(@Param("userId") Integer userId);

    // Получить подписанные назначения с деталями
    @Cacheable(value = "assignments", key = "'acknowledged_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.user.id = :userId AND da.isAcknowledged = true ORDER BY da.acknowledgedAt DESC")
    List<DocumentAssignment> findAcknowledgedByUserIdWithDetails(@Param("userId") Integer userId);

    // Получить назначения админа с загруженными document и user
    @Cacheable(value = "assignments", key = "'byAssignedById_' + #assignedById")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.assignedBy.id = :assignedById ORDER BY da.assignedAt DESC")
    List<DocumentAssignment> findByAssignedByIdWithDetails(@Param("assignedById") Integer assignedById);

    // Получить все назначения с деталями (для showAll)
    @Cacheable(value = "assignments", key = "'allWithDetails'")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user ORDER BY da.assignedAt DESC")
    List<DocumentAssignment> findAllWithDetails();

    // Получить назначения по документу с деталями
    @Cacheable(value = "assignments", key = "'byDocument_' + #document.id")
    @Query("SELECT da FROM DocumentAssignment da JOIN FETCH da.document JOIN FETCH da.user WHERE da.document = :document")
    List<DocumentAssignment> findByDocumentWithDetails(@Param("document") Document document);

    // КАСТОМНЫЕ ОПРОСЫ
    // Получить назначения пользователя (не подписанные) по объекту User
    @Cacheable(value = "assignments", key = "'pendingAssignments_' + #user.id")
    @Query("SELECT da FROM DocumentAssignment da WHERE da.user = ?1 AND da.isAcknowledged = false AND (da.dueDate IS NULL OR da.dueDate >= CURRENT_TIMESTAMP)")
    List<DocumentAssignment> findPendingAssignments(@Param("user") User user);

    // Получить просроченные назначения по объекту User
    @Cacheable(value = "assignments", key = "'overdueAssignments_' + #user.id")
    @Query("SELECT da FROM DocumentAssignment da WHERE da.user = :user AND da.isAcknowledged = false AND da.dueDate < CURRENT_TIMESTAMP")
    List<DocumentAssignment> findOverdueAssignments(@Param("user") User user);

    // Получить подписанные назначения по объекту User
    @Cacheable(value = "assignments", key = "'acknowledgedAssignments_' + #user.id")
    @Query("SELECT da FROM DocumentAssignment da WHERE da.user = :user AND da.isAcknowledged = true")
    List<DocumentAssignment> findAcknowledgedAssignments(@Param("user") User user);

    // Получить назначения пользователя (не подписанные, срок не наступил или null)
    @Cacheable(value = "assignments", key = "'pendingByUser_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da WHERE da.user.id = :userId AND da.isAcknowledged = false AND (da.dueDate IS NULL OR da.dueDate >= CURRENT_TIMESTAMP)")
    List<DocumentAssignment> findPendingByUserId(@Param("userId") Integer userId);

    // Получить просроченные назначения пользователя
    @Cacheable(value = "assignments", key = "'overdueByUser_' + #userId")
    @Query("SELECT da FROM DocumentAssignment da WHERE da.user.id = :userId AND da.isAcknowledged = false AND da.dueDate < CURRENT_TIMESTAMP")
    List<DocumentAssignment> findOverdueByUserId(@Param("userId") Integer userId);
}