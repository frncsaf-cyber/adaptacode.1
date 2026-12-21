package mx.adaptacode.repository;

import mx.adaptacode.entity.StudentExerciseProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentExerciseProgressRepository extends JpaRepository<StudentExerciseProgress, Long> {
    Optional<StudentExerciseProgress> findByStudentIdAndExerciseId(Long studentId, Long exerciseId);
    List<StudentExerciseProgress> findByStudentIdAndExerciseTopicCourseId(Long studentId, Long courseId);
    List<StudentExerciseProgress> findByExerciseTopicCourseId(Long courseId);
}
