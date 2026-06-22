/**
 * репозиторий для назначений
 */
package ru.kolagmk.casud_cap.repository;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kolagmk.casud_cap.model.DocumentAssignment;
import ru.kolagmk.casud_cap.model.User;
import ru.kolagmk.casud_cap.model.Document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentAssignmentRepository extends JpaRepository<DocumentAssignment, Long> {

    @Modifying
    @Transactional
    @Query("DELETE FROM DocumentAssignment da WHERE da.user = :user")
    void deleteByUser(@Param("user") User user);

    // все назначения для юзера
    List<DocumentAssignment> findByUser(User user);

    // все назначения дока
    List<DocumentAssignment> findByDocument(Document document);

    // назначение по доку и юзеру
    Optional<DocumentAssignment> findByDocumentAndUser(Document document, User user);

    // все назначения, созданные админом
    List<DocumentAssignment> findByAssignedBy(User assignedBy);

    // незавершённые назначения для юзера
    List<DocumentAssignment> findByUserAndIsAcknowledgedFalse(User user);

    // колво назначений для дока
    long countByDocument(Document document);

    // колво подтверждённых назначений для дока
    long countByDocumentAndIsAcknowledgedTrue(Document document);

    //каскадное удаление
    void deleteByDocument(Document document);
}
