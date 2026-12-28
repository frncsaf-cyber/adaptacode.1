package mx.adaptacode.repository;

import mx.adaptacode.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Optional<Course> findBySlug(String slug);
    Optional<Course> findByJoinCodeIgnoreCase(String joinCode);
    List<Course> findByTeacherIdAndIsActiveTrueOrderByCreatedAtDesc(Long teacherId);
    boolean existsByIdAndTeacherId(Long id, Long teacherId);
}
