package mx.adaptacode.repository;

import mx.adaptacode.entity.Lesson;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    List<Lesson> findByCourseIdIsNullAndIsActiveTrueOrderByOrderIndexAsc();
    List<Lesson> findByCourseIdInAndIsActiveTrueOrderByOrderIndexAsc(Collection<Long> courseIds);
    List<Lesson> findByCourseIdAndIsActiveTrueOrderByOrderIndexAsc(Long courseId);

    @Query("select coalesce(max(l.orderIndex), 0) from Lesson l")
    int maxOrderIndex();
    Optional<Lesson> findBySlug(String slug);
}
