package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.TopicRoadmapDto;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.StudentProgressResponse;
import mx.adaptacode.entity.*;
import mx.adaptacode.repository.*;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExerciseServiceTest {

    private final ExerciseRepository exerciseRepo = mock(ExerciseRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final StudentExerciseProgressRepository progressRepo = mock(StudentExerciseProgressRepository.class);
    private final AttemptRepository attemptRepo = mock(AttemptRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final LessonCompletionRepository completionRepo = mock(LessonCompletionRepository.class);
    private final LessonAttemptRepository lessonAttemptRepo = mock(LessonAttemptRepository.class);
    private final AdaptiveEngineService adaptiveEngine = mock(AdaptiveEngineService.class);
    private final TutorService tutorService = mock(TutorService.class);

    private final ExerciseService service = new ExerciseService(
            exerciseRepo,
            enrollmentRepo,
            progressRepo,
            attemptRepo,
            userRepo,
            courseRepo,
            completionRepo,
            lessonAttemptRepo,
            adaptiveEngine,
            tutorService,
            new ObjectMapper()
    );

    @Test
    void progressComputesXpBarDailyGoalAchievementsAndReviewSuggestion() {
        Course course = new Course();
        setId(course, 1L);

        User student = new User();
        setId(student, 10L);
        student.setXp(185);
        student.setCurrentStreak(3);
        student.setTimezone("America/Mexico_City");

        Lesson failedLesson = new Lesson();
        failedLesson.setId(2L);
        failedLesson.setTitle("Condicionales");

        LessonAttempt failedAttempt = new LessonAttempt();
        failedAttempt.setLesson(failedLesson);
        failedAttempt.setStatus(LessonAttemptStatus.FAILED);
        failedAttempt.setLivesRemaining(0);

        LessonCompletion completionToday = new LessonCompletion();
        completionToday.setLesson(failedLesson);
        try {
            Field f = LessonCompletion.class.getDeclaredField("completedAt");
            f.setAccessible(true);
            f.set(completionToday, LocalDateTime.now());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        TopicRoadmapDto doneTopic = new TopicRoadmapDto(
                1L, "var", "Variables", "Variables", true, true, 1.0, 1, 1, List.of()
        );

        StudentExerciseProgress p1 = new StudentExerciseProgress();
        p1.setIsSolved(true);
        p1.setHintsUsed(0);
        p1.setAttemptsCount(2);

        when(courseRepo.findById(1L)).thenReturn(Optional.of(course));
        when(enrollmentRepo.existsByCourseIdAndStudentIdAndStatus(1L, 10L, EnrollmentStatus.ACTIVE)).thenReturn(true);
        when(userRepo.findById(10L)).thenReturn(Optional.of(student));
        when(attemptRepo.findByStudentIdAndCourseIdOrderByCreatedAtAsc(10L, 1L)).thenReturn(List.of());
        when(adaptiveEngine.buildTopicRoadmap(10L, 1L)).thenReturn(List.of(doneTopic));
        when(progressRepo.findByStudentIdAndExerciseTopicCourseId(10L, 1L)).thenReturn(List.of(p1));
        when(completionRepo.findByStudentId(10L)).thenReturn(List.of(completionToday));
        when(lessonAttemptRepo.findByStudentIdOrderByStartedAtDesc(10L)).thenReturn(List.of(failedAttempt));

        StudentProgressResponse res = service.getStudentProgress(10L, 1L);

        assertEquals(35, res.xpInLevel());
        assertEquals(150, res.xpForNextLevel());
        assertTrue(res.todayActions() >= 1);
        assertEquals(1, res.dailyGoalTarget());
        assertNotNull(res.reviewSuggestion());
        assertEquals("LESSON", res.reviewSuggestion().kind());
        assertEquals(2L, res.reviewSuggestion().targetId());
        assertTrue(res.achievements().stream().anyMatch(a -> a.code().equals("NO_HINTS") && a.unlocked()));
        assertTrue(res.achievements().stream().anyMatch(a -> a.code().equals("BUG_HUNTER") && a.unlocked()));
        assertTrue(res.achievements().stream().anyMatch(a -> a.code().equals("STREAK_3") && a.unlocked()));
        assertTrue(res.achievements().stream().anyMatch(a -> a.code().equals("TOPIC_MASTER") && a.unlocked()));
    }

    private static void setId(Object target, Long id) {
        try {
            Field f = target.getClass().getDeclaredField("id");
            f.setAccessible(true);
            f.set(target, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
