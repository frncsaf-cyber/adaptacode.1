package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.AdaptiveConfig;
import mx.adaptacode.entity.Attempt;
import mx.adaptacode.entity.Course;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AdaptiveEngineServiceTest {

    private final AdaptiveEngineService service = new AdaptiveEngineService(
            null, null, null, null, new ObjectMapper()
    );

    @Test
    void levelCalculationsMatchPrototypeRules() {
        assertEquals(1, service.levelOf(0));
        assertEquals("Inicial", service.levelName(1));
        assertEquals(2, service.levelOf(150));
        assertEquals("Básico", service.levelName(2));
        assertEquals(5, service.levelOf(600));
        assertEquals("Experto", service.levelName(6));
    }

    @Test
    void averageRecentHandlesWindowCorrectly() {
        Attempt pass = new Attempt();
        pass.setPassed(true);
        Attempt fail = new Attempt();
        fail.setPassed(false);

        Double acc = service.averageRecent(List.of(pass, fail, pass, pass), 3);
        assertNotNull(acc);
        assertEquals(2.0 / 3.0, acc, 0.0001);
    }

    @Test
    void parseConfigFallsBackToDefaultsWhenInvalid() {
        Course course = new Course();
        course.setAdaptiveConfigJson("{invalid");
        AdaptiveConfig cfg = service.parseConfig(course);
        assertEquals(5, cfg.reviewWindow());
        assertEquals(0.85, cfg.levelUpThreshold());
    }
}
