package mx.adaptacode.repository;

import mx.adaptacode.entity.PlacementQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlacementQuestionRepository extends JpaRepository<PlacementQuestion, Long> {
    List<PlacementQuestion> findByIsActiveTrueOrderByOrderIndexAsc();
}
