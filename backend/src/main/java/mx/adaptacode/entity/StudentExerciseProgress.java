package mx.adaptacode.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "student_exercise_progress",
       uniqueConstraints = @UniqueConstraint(name = "uq_progress_student_exercise", columnNames = {"student_id", "exercise_id"}))
public class StudentExerciseProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @Column(name = "draft_code", columnDefinition = "MEDIUMTEXT")
    private String draftCode;

    @Column(name = "hints_used", nullable = false)
    private Integer hintsUsed = 0;

    @Column(name = "attempts_count", nullable = false)
    private Integer attemptsCount = 0;

    @Column(name = "is_solved", nullable = false)
    private Boolean isSolved = false;

    @Column(name = "first_solved_at")
    private LocalDateTime firstSolvedAt;

    @Column(name = "best_xp_awarded", nullable = false)
    private Integer bestXpAwarded = 0;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getStudent() { return student; }
    public void setStudent(User student) { this.student = student; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }
    public String getDraftCode() { return draftCode; }
    public void setDraftCode(String draftCode) { this.draftCode = draftCode; }
    public Integer getHintsUsed() { return hintsUsed; }
    public void setHintsUsed(Integer hintsUsed) { this.hintsUsed = hintsUsed; }
    public Integer getAttemptsCount() { return attemptsCount; }
    public void setAttemptsCount(Integer attemptsCount) { this.attemptsCount = attemptsCount; }
    public Boolean getIsSolved() { return isSolved; }
    public void setIsSolved(Boolean solved) { isSolved = solved; }
    public LocalDateTime getFirstSolvedAt() { return firstSolvedAt; }
    public void setFirstSolvedAt(LocalDateTime firstSolvedAt) { this.firstSolvedAt = firstSolvedAt; }
    public Integer getBestXpAwarded() { return bestXpAwarded; }
    public void setBestXpAwarded(Integer bestXpAwarded) { this.bestXpAwarded = bestXpAwarded; }
}
