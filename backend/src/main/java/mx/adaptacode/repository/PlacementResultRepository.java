package mx.adaptacode.repository;

import mx.adaptacode.entity.PlacementResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PlacementResultRepository extends JpaRepository<PlacementResult, Long> {
    Optional<PlacementResult> findByStudentId(Long studentId);
    boolean existsByStudentId(Long studentId);

    @Query("""
            SELECT pr FROM PlacementResult pr
            JOIN FETCH pr.student s
            WHERE s.role = mx.adaptacode.entity.Role.STUDENT
              AND s.isActive = true
              AND NOT EXISTS (
                SELECT 1 FROM Enrollment e
                WHERE e.student.id = s.id
                  AND e.status = mx.adaptacode.entity.EnrollmentStatus.ACTIVE
              )
            ORDER BY pr.completedAt DESC
            """)
    List<PlacementResult> findPendingStudents();
}
