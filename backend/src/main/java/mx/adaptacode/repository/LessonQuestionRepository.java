package mx.adaptacode.repository;

import mx.adaptacode.entity.LessonQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonQuestionRepository extends JpaRepository<LessonQuestion, Long> {
    List<LessonQuestion> findByLessonIdOrderByOrderIndexAsc(Long lessonId);
}
