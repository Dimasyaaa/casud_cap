/**
 * Сущность доков
 */
package ru.kolagmk.casud_cap.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
public class Document {

    // id документа
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // название дока
    @Column(nullable = false)
    private String title;

    // описание дока
    @Column(nullable = false, length = 100)
    private String description;

    // Имя файла
    @Column(nullable = false)
    private String fileName;

    // путь к файлу
    @Column(nullable = false)
    private String filePath;

    // кто загрузил
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "uploaded_by", referencedColumnName = "id")
    private User uploadedBy;


    // дата загрузки
    @Column(name = "uploaded_at")
    private LocalDateTime uploadedAt = LocalDateTime.now();

    // размер файла в байтах
    @Column(name = "file_size")
    private Long fileSize;

    // тип файла
    @Column(name = "file_type")
    private String fileType;

    // конструкторы
    public Document() {}

    public Document(String title, String fileName) {
        this.title = title;
        this.fileName = fileName;
        this.uploadedAt = LocalDateTime.now();
    }

    // геттеры и сеттеры

    // id
    public Integer getId() {
        return id;
    }
    public void setId(Integer id) {
        this.id = id;
    }

    // название дока
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    // описание дока
    public String getDescription() { // Добавлен геттер
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    // имя файла
    public String getFileName() {
        return fileName;
    }
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    // расположение файла
    public String getFilePath() {
        return filePath;
    }
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    // дата загрузки
    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }
    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    // кто загрузил
    public User getUploadedBy() {
        return uploadedBy;
    }
    public void setUploadedBy(User uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    // размер файла
    public Long getFileSize() {
        return fileSize;
    }
    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    //тип файла
    public String getFileType() {
        return fileType;
    }
    public void setFileType(String fileType) {
        this.fileType = fileType;
    }
}
