/**
 * репозиторий для работы с поручениями
 */
package ru.kolagmk.casud_cap.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kolagmk.casud_cap.model.Task;
import ru.kolagmk.casud_cap.model.TaskStatus;
import ru.kolagmk.casud_cap.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("SELECT t FROM Task t " +
            "LEFT JOIN FETCH t.subTasks " +
            "WHERE t.id = :taskId")
    Optional<Task> findByIdFetchSubTasks(@Param("taskId") Long taskId);

    // Для случаев, когда subTasks не нужны
    @Query("SELECT t FROM Task t WHERE t.id = :taskId")
    Optional<Task> findByIdWithoutSubTasks(@Param("taskId") Long taskId);


    // найти все поручения для пользователя (кому назначены)
    List<Task> findByAssignee(User assignee);

    // найти все поручения созданные пользователем
    List<Task> findByCreator(User creator);

    // найти все поручения по статусу
    List<Task> findByStatus(TaskStatus status);

    // найти вложенные поручения (по родителю)
    List<Task> findByParentTask(Task parentTask);

    // найти поручения для пользователя с определённым статусом
    List<Task> findByAssigneeAndStatus(User assignee, TaskStatus status);

    // каскадное удаление

    // Удаление всех подчинённых задач по родительской задаче
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.parentTask.id = :parentTaskId")
    void deleteByParentTaskId(@Param("parentTaskId") Long parentTaskId);

    // Подсчёт подчинённых задач
    long countByParentTaskId(Long parentTaskId);

    // Удаление задач, где пользователь — исполнитель (assignee)
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.assignee = :user")
    void deleteByAssignee(@Param("user") User user);

    // Удаление задач, где пользователь — создатель (creator)
    @Modifying
    @Transactional
    @Query("DELETE FROM Task t WHERE t.creator = :user")
    void deleteByCreator(@Param("user") User user);
}