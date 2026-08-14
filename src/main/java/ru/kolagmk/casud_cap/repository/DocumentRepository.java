/**
 * репозиторий для работы с доками
 */
package ru.kolagmk.casud_cap.repository;

import java.util.List;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import ru.kolagmk.casud_cap.model.Document;
import ru.kolagmk.casud_cap.model.User;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Integer> {

    // БАЗОВЫЕ МЕТОДЫ

    // Получить документы пользователя
    List<Document> findByUploadedBy(User uploadedBy);

    // Получить документы, отсортированные по дате загрузки (новые сверху)
    List<Document> findAllByOrderByUploadedAtDesc();

    // Найти по названию (для поиска)
    List<Document> findByTitleContainingIgnoreCase(String title);

    // СЧЕТЧИКИ

    // Количество документов, загруженных конкретным пользователем
    @Cacheable(value = "documents", key = "'countUploadedBy_' + #uploadedBy.id")
    long countByUploadedBy(User uploadedBy);

    // ОПТИМИЗИРОВАННЫЕ МЕТОДЫ JOIN FETCH

    // Получить документы пользователя с загруженным uploadedBy
    @Cacheable(value = "documents", key = "'uploadedById_' + #uploadedById")
    @Query("SELECT d FROM Document d LEFT JOIN FETCH d.uploadedBy WHERE d.uploadedBy.id = :uploadedById ORDER BY d.uploadedAt DESC")
    List<Document> findByUploadedByIdWithDetails(@Param("uploadedById") Integer uploadedById);

    // Получить все документы с загруженным uploadedBy
    @Cacheable(value = "documents", key = "'allWithUploadedBy'")
    @Query("SELECT d FROM Document d LEFT JOIN FETCH d.uploadedBy ORDER BY d.uploadedAt DESC")
    List<Document> findAllWithUploadedBy();
}