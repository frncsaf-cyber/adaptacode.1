package mx.adaptacode.repository;

import mx.adaptacode.entity.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    List<Exercise> findByTopicIdAndIsActiveTrueOrderByOrderIndexAsc(Long topicId);
    List<Exercise> findByTopicCourseIdAndIsActiveTrueOrderByTopicOrderIndexAscOrderIndexAsc(Long courseId);
}
