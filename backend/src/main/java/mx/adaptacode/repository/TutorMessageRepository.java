package mx.adaptacode.repository;

import mx.adaptacode.entity.TutorMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TutorMessageRepository extends JpaRepository<TutorMessage, Long> {
    List<TutorMessage> findByStudentIdAndExerciseIdOrderByCreatedAtAsc(Long studentId, Long exerciseId);
}
