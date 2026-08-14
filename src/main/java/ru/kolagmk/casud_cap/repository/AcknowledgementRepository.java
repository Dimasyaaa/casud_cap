/**
 * репозиторий для подтверждений
 */

package ru.kolagmk.casud_cap.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.transaction.Transactional;

import ru.kolagmk.casud_cap.model.Acknowledgement;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;

@Repository
public interface AcknowledgementRepository extends JpaRepository<Acknowledgement, Long> {

    // Все подтверждения для конкретного назначения
    List<Acknowledgement> findByAssignment(DocumentAssignment assignment);

    // Все подтверждения пользователя
    List<Acknowledgement> findByUser(User user);

    // Подтверждение по назначению и пользователю
    Optional<Acknowledgement> findByAssignmentAndUser(DocumentAssignment assignment, User user);

    // Каскадное удаление подтверждений при удалении пользователя
    @Modifying
    @Transactional
    @Query("DELETE FROM Acknowledgement a WHERE a.user = :user")
    void deleteByUser(@Param("user") User user);

    // Каскадное удаление подтверждений при удалении назначения
    @Modifying
    @Transactional
    @Query("DELETE FROM Acknowledgement a WHERE a.assignment = :assignment")
    void deleteByAssignment(@Param("assignment") DocumentAssignment assignment);
}