/**
 * Сущность ознакомления с док
 */
package ru.kolagmk.casud_cap.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "acknowledgements")

public class Acknowledgement {

    // id подтверждения
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // связь с назначением документа
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assignment_id", referencedColumnName = "id")
    private DocumentAssignment assignment;

    // пользователь, который подтвердил ознакомление
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private User user;

    // дата подтверждения ознакомления
    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt = LocalDateTime.now();

    // комментарии к подтверждению (опционально)
    @Column(name = "notes", nullable = true, length = 500)
    private String notes;

    // конструкторы

    public Acknowledgement() {}

    public Acknowledgement(DocumentAssignment assignment, User user) {
        this.assignment = assignment;
        this.user = user;
        this.confirmedAt = LocalDateTime.now();
    }

    public Acknowledgement(DocumentAssignment assignment, User user, String notes) {
        this(assignment, user);
        this.notes = notes;
    }

    // геттеры и сеттеры

    // id
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    // назначение документа
    public DocumentAssignment getAssignment() {
        return assignment;
    }
    public void setAssignment(DocumentAssignment assignment) {
        this.assignment = assignment;
    }

    // пользователь
    public User getUser() {
        return user;
    }
    public void setUser(User user) {
        this.user = user;
    }

    // дата подтверждения
    public LocalDateTime getConfirmedAt() {
        return confirmedAt;
    }
    public void setConfirmedAt(LocalDateTime confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    // комментарии
    public String getNotes() {
        return notes;
    }
    public void setNotes(String notes) {
        this.notes = notes;
    }
}
