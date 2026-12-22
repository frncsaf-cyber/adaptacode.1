package mx.adaptacode.repository;

import mx.adaptacode.entity.LessonCompletion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonCompletionRepository extends JpaRepository<LessonCompletion, Long> {
    List<LessonCompletion> findByStudentId(Long studentId);
    Optional<LessonCompletion> findByStudentIdAndLessonId(Long studentId, Long lessonId);
    boolean existsByStudentIdAndLessonId(Long studentId, Long lessonId);
}
