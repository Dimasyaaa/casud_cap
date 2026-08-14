/**
 * репозиторий для работы с поручениями
 */
package ru.kolagmk.casud_cap.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.transaction.Transactional;

import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.User;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // БАЗОВЫЕ МЕТОДЫ

    // Найти все поручения для пользователя (кому назначены)
    List<Task> findByAssignee(User assignee);

    // Найти все поручения созданные пользователем
    List<Task> findByCreator(User creator);

    // Найти все поручения по статусу
    List<Task> findByStatus(TaskStatus status);

    // Найти поручения созданные/назначенные конкретным админом по статусу
    List<Task> findByCreatorAndStatus(User creator, TaskStatus status);

    // Найти поручения исполнителя по статусу
    List<Task> findByAssigneeAndStatus(User assignee, TaskStatus status);

    // Найти вложенные поручения (по родителю)
    List<Task> findByParentTaskId(Long parentTaskId);

    // МЕТОДЫ С ЗАГРУЗКОЙ ПОДЗАДАЧ

    // Найти задачу с загруженными подзадачами
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.subTasks WHERE t.id = :taskId")
    Optional<Task> findByIdFetchSubTasks(@Param("taskId") Long taskId);

    // Найти задачу без загрузки подзадач
    @Query("SELECT t FROM Task t WHERE t.id = :taskId")
    Optional<Task> findByIdWithoutSubTasks(@Param("taskId") Long taskId);

    // СЧЁТЧИКИ (для дашборда)

    // Количество поручений по статусу
    @Cacheable(value = "tasks", key = "'countByStatus_' + #status")
    long countByStatus(TaskStatus status);

    // Количество задач создателя
    @Cacheable(value = "tasks", key = "'countByCreator_' + #creator.id")
    long countByCreator(User creator);

    // Количество задач исполнителя
    @Cacheable(value = "tasks", key = "'countByAssignee_' + #assignee.id")
    long countByAssignee(User assignee);

    // Количество задач исполнителя по статусу
    @Cacheable(value = "tasks", key = "'countByAssigneeAndStatus_' + #assignee.id + '_' + #status")
    long countByAssigneeAndStatus(User assignee, TaskStatus status);

    // ОПТИМИЗИРОВАННЫЕ МЕТОДЫ JOIN FETCH

    // Получить задачи исполнителя с загруженными assignee и creator
    @Cacheable(value = "tasks", key = "'byAssigneeId_' + #assigneeId")
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee LEFT JOIN FETCH t.creator WHERE t.assignee.id = :assigneeId")
    List<Task> findByAssigneeIdWithDetails(@Param("assigneeId") Integer assigneeId);

    // Получить задачи создателя с загруженными assignee и creator
    @Cacheable(value = "tasks", key = "'byCreatorId_' + #creatorId")
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee LEFT JOIN FETCH t.creator WHERE t.creator.id = :creatorId")
    List<Task> findByCreatorIdWithDetails(@Param("creatorId") Integer creatorId);

    // Получить все задачи с загруженными assignee и creator
    @Cacheable(value = "tasks", key = "'allWithDetails'")
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee LEFT JOIN FETCH t.creator")
    List<Task> findAllWithDetails();

    // КАСКАДНОЕ УДАЛЕНИЕ

    // Удаление всех подчинённых задач по родительской задаче
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.parentTask.id = :parentTaskId")
    void deleteByParentTaskId(@Param("parentTaskId") Long parentTaskId);

    // Удаление задач, где пользователь — исполнитель
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.assignee = :user")
    void deleteByAssignee(@Param("user") User user);

    // Удаление задач, где пользователь — создатель
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.creator = :user")
    void deleteByCreator(@Param("user") User user);
}