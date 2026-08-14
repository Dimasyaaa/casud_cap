/**
 * Сущность назначение доков юзеру
 */
package ru.kolagmk.casud_cap.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "document_assignments")
public class DocumentAssignment {

    // id назначения
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // назначенный документ
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "document_id", referencedColumnName = "id")
    private Document document;

    // юзер, которому назначен документ
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private User user;

    // админ, который назначил документ
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_by", referencedColumnName = "id")
    private User assignedBy;

    // срок окончания (дата, без времени)
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    // дата назначения документа
    @Column(name = "assigned_at")
    private LocalDateTime assignedAt = LocalDateTime.now();

    // подтверждение ознакомления
    @Column(name = "is_acknowledged")
    private boolean isAcknowledged = false;

    // дата подтверждения ознакомления
    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;

    // конструкторы

    public DocumentAssignment() {}

    public DocumentAssignment(Document document, User user, User assignedBy) {
        this.document = document;
        this.user = user;
        this.assignedBy = assignedBy;
        this.assignedAt = LocalDateTime.now();
    }

    // геттеры и сеттеры

    // id
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    // документ
    public Document getDocument() {
        return document;
    }
    public void setDocument(Document document) {
        this.document = document;
    }

    // пользователь
    public User getUser() {
        return user;
    }
    public void setUser(User user) {
        this.user = user;
    }

    // кто назначил
    public User getAssignedBy() {
        return assignedBy;
    }
    public void setAssignedBy(User assignedBy) {
        this.assignedBy = assignedBy;
    }

    // дата назначения
    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }
    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }

    // подтверждено ли ознакомление
    public boolean isAcknowledged() {
        return isAcknowledged;
    }
    public void setAcknowledged(boolean acknowledged) {
        isAcknowledged = acknowledged;
    }

    // дата подтверждения
    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    // срок окончания
    public LocalDateTime getDueDate() {
        return dueDate;
    }
    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }
}
