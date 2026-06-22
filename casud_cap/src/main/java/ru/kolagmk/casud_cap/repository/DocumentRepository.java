/**
 * репозиторий для работы с доками
 */
package ru.kolagmk.casud_cap.repository;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Integer> {

    // док по названию
    Optional<Document> findByTitle(String title);

    // док по части названия(поиск)
    List<Document> findByTitleContaining(String titlePart);

    // все доки, загруженные определённым юзером
    List<Document> findByUploadedBy(User uploadedBy);

    // доки по названию или описанию
    List<Document> findByTitleContainingOrDescriptionContaining(
            String titlePart, String descriptionPart);

    // все доки в системе
    long count();

    // доки, загруженные определённым юзером
    long countByUploadedBy(User uploadedBy);

    // доки с определённым именем файла
    List<Document> findByFileName(String fileName);

}
