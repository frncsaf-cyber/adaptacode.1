package mx.adaptacode.repository;

import mx.adaptacode.entity.TeacherInvite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TeacherInviteRepository extends JpaRepository<TeacherInvite, Long> {
    Optional<TeacherInvite> findByCode(String code);
}
