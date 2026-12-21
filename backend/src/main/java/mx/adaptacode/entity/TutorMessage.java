package mx.adaptacode.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tutor_messages")
public class TutorMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('USER','TUTOR')")
    private TutorSender sender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('RULES','LLM','HINT','USER_INPUT')")
    private TutorSource source;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "hint_level")
    private Integer hintLevel;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }
    public TutorSender getSender() { return sender; }
    public void setSender(TutorSender sender) { this.sender = sender; }
    public TutorSource getSource() { return source; }
    public void setSource(TutorSource source) { this.source = source; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Integer getHintLevel() { return hintLevel; }
    public void setHintLevel(Integer hintLevel) { this.hintLevel = hintLevel; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
