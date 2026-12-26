package mx.adaptacode.repository;

import mx.adaptacode.entity.LessonAttempt;
import mx.adaptacode.entity.LessonAttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonAttemptRepository extends JpaRepository<LessonAttempt, Long> {
    Optional<LessonAttempt> findByIdAndStudentId(Long id, Long studentId);
    List<LessonAttempt> findByStudentIdAndLessonIdAndStatus(Long studentId, Long lessonId, LessonAttemptStatus status);
    List<LessonAttempt> findByStudentIdOrderByStartedAtDesc(Long studentId);
}
