package mx.adaptacode.repository;

import mx.adaptacode.entity.Attempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {
    List<Attempt> findByStudentIdAndCourseIdOrderByCreatedAtAsc(Long studentId, Long courseId);
    List<Attempt> findByCourseIdOrderByCreatedAtAsc(Long courseId);
    List<Attempt> findTop20ByStudentIdAndCourseIdOrderByCreatedAtDesc(Long studentId, Long courseId);
}
