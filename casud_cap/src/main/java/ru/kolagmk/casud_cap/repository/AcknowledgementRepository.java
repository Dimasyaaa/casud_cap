/**
 * репозиторий для подтвержений
 */

package ru.kolagmk.casud_cap.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kolagmk.casud_cap.model.Acknowledgement;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AcknowledgementRepository extends JpaRepository<Acknowledgement, Long> {

    @Modifying
    @Transactional
    @Query("DELETE FROM Acknowledgement a WHERE a.user = :user")
    void deleteByUser(@Param("user") User user);

    // все подтверждения для конкретного назначения
    List<Acknowledgement> findByAssignment(DocumentAssignment assignment);

    // все подтверждения пользователя
    List<Acknowledgement> findByUser(User user);

    // подтверждение по назначению и пользователю
    Optional<Acknowledgement> findByAssignmentAndUser(DocumentAssignment assignment, User user);

    // подтверждения с омментами (notes не null)
    List<Acknowledgement> findByNotesIsNotNull();

    // колво подтверждений для назначения
    long countByAssignment(DocumentAssignment assignment);

    //каскадное удаление
    void deleteByAssignment(DocumentAssignment assignment);
}
