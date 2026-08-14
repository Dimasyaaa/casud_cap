package ru.kolagmk.casud_cap.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import org.hibernate.Hibernate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // название поручения
    @Column(nullable = false)
    private String title;

    // описание поручения
    @Column(length = 300)
    private String description;

    // файл (необязательный)
    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_path")
    private String filePath;

    // кто создал поручение
    @ManyToOne
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    // кому предназначено
    @ManyToOne
    @JoinColumn(name = "assignee_id", nullable = false)
    private User assignee;

    // приоритет поручения
    @Enumerated(EnumType.STRING)
    private TaskPriority priority = TaskPriority.MEDIUM;

    // родительская задача (связь один‑ко‑многим)
    @ManyToOne
    @JoinColumn(name = "parent_task_id")
    private Task parentTask;

    // подчинённые задачи (обратная связь)
    @OneToMany(mappedBy = "parentTask", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Task> subTasks = new ArrayList<>();

    // дата создания
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    // срок выполнения
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    // статус задачи
    @Enumerated(EnumType.STRING)
    private TaskStatus status = TaskStatus.NEW;

    // дата выполнения
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // комментарии
    @Column(length = 300)
    private String completionComment;

    // информация о переадресации
    @Column(name = "reassigned_to_id")
    private Integer reassignedToId;

    @Column(name = "reassigned_at")
    private LocalDateTime reassignedAt;

    @Column(name = "reassign_comment", length = 300)
    private String reassignComment;


    // конструкторы
    public Task() {}

    public Task(String title, String description, User creator, User assignee) {
        this.title = title;
        this.description = description;
        this.creator = creator;
        this.assignee = assignee;
        this.createdAt = LocalDateTime.now();
        this.status = TaskStatus.NEW;
    }

    // геттеры и сеттеры

    // ID
    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    // название
    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    // описание
    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public String getFileName() {
        return fileName;
    }
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    // файл
    public String getFilePath() {
        return filePath;
    }
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    // важность задачи
    public TaskPriority getPriority() {
        return priority;
    }
    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    // создатель поручения
    public User getCreator() {
        return creator;
    }
    public void setCreator(User creator) {
        this.creator = creator;
    }

    // исполнитель
    public User getAssignee() {
        return assignee;
    }
    public void setAssignee(User assignee) {
        this.assignee = assignee;
    }

    // родительская задача
    @JsonBackReference
    public Task getParentTask() {
        return parentTask;
    }

    public void setParentTask(Task parentTask) {
        this.parentTask = parentTask;
    }

    // подчинённые задачи
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public List<Task> getSubTasks() {
        if (Hibernate.isInitialized(subTasks)) {
            return subTasks;
        }
        return null;
    }

    public void setSubTasks(List<Task> subTasks) {
        this.subTasks = subTasks;
    }

    // дата создания
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // срок выполнения
    public LocalDateTime getDueDate() {
        return dueDate;
    }
    public void setDueDate(LocalDateTime dueDate) {
        this.dueDate = dueDate;
    }

    // статус
    public TaskStatus getStatus() {
        return status;
    }
    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    // дата выполнения
    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    // комментарии
    public String getCompletionComment() {
        return completionComment;
    }
    public void setCompletionComment(String completionComment) {
        this.completionComment = completionComment;
    }

    // переадресация
    public Integer getReassignedToId() {
        return reassignedToId;
    }
    public void setReassignedToId(Integer reassignedToId) {
        this.reassignedToId = reassignedToId;
    }

    public LocalDateTime getReassignedAt() {
        return reassignedAt;
    }
    public void setReassignedAt(LocalDateTime reassignedAt) {
        this.reassignedAt = reassignedAt;
    }

    public String getReassignComment() {
        return reassignComment;
    }
    public void setReassignComment(String reassignComment) {
        this.reassignComment = reassignComment;
    }
}
