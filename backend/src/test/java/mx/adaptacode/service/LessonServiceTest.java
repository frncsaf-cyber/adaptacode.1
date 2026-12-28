package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.LessonDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LessonServiceTest {

    private final LessonRepository lessonRepo = mock(LessonRepository.class);
    private final LessonQuestionRepository questionRepo = mock(LessonQuestionRepository.class);
    private final LessonAttemptRepository attemptRepo = mock(LessonAttemptRepository.class);
    private final LessonCompletionRepository completionRepo = mock(LessonCompletionRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final AdaptiveEngineService adaptiveEngine = new AdaptiveEngineService(null, null, null, null, objectMapper);
    private final LessonService service = new LessonService(
            lessonRepo, questionRepo, attemptRepo, completionRepo, userRepo, adaptiveEngine, objectMapper, enrollmentRepo
    );

    @Test
    void fillBlankNormalizesSpacesSemicolonAndQuotes() {
        assertEquals("i<5", LessonService.normalizeFillBlank("  i < 5 ; "));
        assertEquals("i<5", LessonService.normalizeFillBlank("i<5"));
        assertEquals("\"hola\"", LessonService.normalizeFillBlank("'hola';"));
        assertEquals("a.length-1", LessonService.normalizeFillBlank(" a.length - 1 "));
    }

    @Test
    void gradesAllThreeQuestionTypesIncludingAcceptedAlternatives() throws Exception {
        var mc = objectMapper.readTree("{\"accepted\":[\"const\"],\"display\":\"const\"}");
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.MULTIPLE_CHOICE, mc,
                new LessonAnswerRequest(1L, "const", null)));
        assertFalse(LessonService.gradeQuestion(LessonQuestionType.MULTIPLE_CHOICE, mc,
                new LessonAnswerRequest(1L, "let", null)));

        var q15 = objectMapper.readTree("{\"accepted\":[\"n++\",\"++n\",\"n+=1\",\"n=n+1\"],\"display\":\"n++\"}");
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.FILL_BLANK, q15,
                new LessonAnswerRequest(2L, " ++n; ", null)));
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.FILL_BLANK, q15,
                new LessonAnswerRequest(2L, "n = n + 1", null)));

        var q17 = objectMapper.readTree("{\"accepted\":[\"i<5\",\"i<=4\",\"i!==5\"],\"display\":\"i < 5\"}");
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.FILL_BLANK, q17,
                new LessonAnswerRequest(3L, "i<5", null)));
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.FILL_BLANK, q17,
                new LessonAnswerRequest(3L, "i !== 5", null)));

        var ord = objectMapper.readTree("{\"lines\":[\"let a = 1;\",\"a += 2;\",\"console.log(a);\"]}");
        assertTrue(LessonService.gradeQuestion(LessonQuestionType.ORDER_LINES, ord,
                new LessonAnswerRequest(4L, null, List.of("let a = 1;", "a += 2;", "console.log(a);"))));
        assertFalse(LessonService.gradeQuestion(LessonQuestionType.ORDER_LINES, ord,
                new LessonAnswerRequest(4L, null, List.of("a += 2;", "let a = 1;", "console.log(a);"))));
    }

    @Test
    void shuffleOrderLinesNeverMatchesCorrectOrder() {
        List<String> correct = List.of("let a = 1;", "a += 2;", "console.log(a);");
        for (int i = 0; i < 30; i++) {
            List<String> shuffled = LessonService.shuffleNotMatchingOrder(correct, correct);
            assertEquals(correct.size(), shuffled.size());
            assertNotEquals(correct, shuffled);
        }
    }

    @Test
    void lockedLessonIsRejected() {
        Lesson l1 = makeLesson(1L, "var", 1, 30);
        Lesson l2 = makeLesson(2L, "if", 2, 30);

        when(lessonRepo.findById(2L)).thenReturn(Optional.of(l2));
        when(lessonRepo.findByCourseIdIsNullAndIsActiveTrueOrderByOrderIndexAsc()).thenReturn(List.of(l1, l2));
        when(completionRepo.findByStudentId(10L)).thenReturn(List.of());

        ApiException ex = assertThrows(ApiException.class, () -> service.startLesson(10L, 2L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertEquals("LESSON_LOCKED", ex.getCode());
    }

    @Test
    void losingThreeLivesMarksAttemptFailedAndAdvances() {
        User student = makeStudent(10L, 0);
        Lesson lesson = makeLesson(1L, "var", 1, 30);
        LessonQuestion q1 = makeQuestion(1L, lesson, 1);
        LessonQuestion q2 = makeQuestion(2L, lesson, 2);
        LessonQuestion q3 = makeQuestion(3L, lesson, 3);

        LessonAttempt attempt = new LessonAttempt();
        attempt.setId(50L);
        attempt.setStudent(student);
        attempt.setLesson(lesson);
        attempt.setLivesRemaining(3);
        attempt.setCurrentIndex(0);

        when(attemptRepo.findById(50L)).thenReturn(Optional.of(attempt));
        when(questionRepo.findByLessonIdOrderByOrderIndexAsc(1L)).thenReturn(List.of(q1, q2, q3));
        when(userRepo.findById(10L)).thenReturn(Optional.of(student));
        when(completionRepo.existsByStudentIdAndLessonId(10L, 1L)).thenReturn(false);

        LessonAnswerResponse r1 = service.submitAnswer(10L, 1L, 50L, new LessonAnswerRequest(1L, "wrong", null));
        assertEquals(2, r1.livesRemaining());
        assertEquals(1, r1.currentIndex());
        assertEquals(LessonAttemptStatus.IN_PROGRESS, r1.attemptStatus());

        LessonAnswerResponse r2 = service.submitAnswer(10L, 1L, 50L, new LessonAnswerRequest(2L, "wrong", null));
        assertEquals(1, r2.livesRemaining());
        assertEquals(2, r2.currentIndex());

        LessonAnswerResponse r3 = service.submitAnswer(10L, 1L, 50L, new LessonAnswerRequest(3L, "wrong", null));
        assertEquals(0, r3.livesRemaining());
        assertEquals(LessonAttemptStatus.FAILED, r3.attemptStatus());
        assertEquals(0, r3.xpAwarded());
        verify(completionRepo, never()).save(any());
    }

    @Test
    void repeatingCompletedLessonDoesNotAwardExtraXp() {
        User student = makeStudent(10L, 60);
        Lesson lesson = makeLesson(1L, "var", 1, 30);
        LessonQuestion q1 = makeQuestion(1L, lesson, 1);

        LessonAttempt attempt = new LessonAttempt();
        attempt.setId(77L);
        attempt.setStudent(student);
        attempt.setLesson(lesson);
        attempt.setLivesRemaining(3);
        attempt.setCurrentIndex(0);

        when(attemptRepo.findById(77L)).thenReturn(Optional.of(attempt));
        when(questionRepo.findByLessonIdOrderByOrderIndexAsc(1L)).thenReturn(List.of(q1));
        when(userRepo.findById(10L)).thenReturn(Optional.of(student));
        when(completionRepo.existsByStudentIdAndLessonId(10L, 1L)).thenReturn(true);

        LessonAnswerResponse res = service.submitAnswer(10L, 1L, 77L, new LessonAnswerRequest(1L, "const", null));
        assertTrue(res.correct());
        assertEquals(LessonAttemptStatus.COMPLETED, res.attemptStatus());
        assertTrue(res.alreadyCompleted());
        assertEquals(0, res.xpAwarded());
        assertEquals(60, res.totalXp());
        verify(completionRepo, never()).save(any());
    }

    @Test
    void otherStudentCannotAnswerForeignAttempt() {
        User owner = makeStudent(10L, 0);
        Lesson lesson = makeLesson(1L, "var", 1, 30);
        LessonAttempt attempt = new LessonAttempt();
        attempt.setId(88L);
        attempt.setStudent(owner);
        attempt.setLesson(lesson);

        when(attemptRepo.findById(88L)).thenReturn(Optional.of(attempt));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.submitAnswer(99L, 1L, 88L, new LessonAnswerRequest(1L, "const", null)));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    private Lesson makeLesson(Long id, String slug, int order, int xp) {
        Lesson l = new Lesson();
        l.setId(id);
        l.setSlug(slug);
        l.setTitle(slug);
        l.setDescription("Desc");
        l.setOrderIndex(order);
        l.setXpReward(xp);
        l.setIsActive(true);
        return l;
    }

    private LessonQuestion makeQuestion(Long id, Lesson lesson, int order) {
        LessonQuestion q = new LessonQuestion();
        q.setId(id);
        q.setLesson(lesson);
        q.setQuestionType(LessonQuestionType.MULTIPLE_CHOICE);
        q.setPrompt("Prompt " + id);
        q.setOptionsJson("[\"const\",\"let\"]");
        q.setCorrectAnswerJson("{\"accepted\":[\"const\"],\"display\":\"const\"}");
        q.setExplanation("Explicación");
        q.setOrderIndex(order);
        return q;
    }

    private User makeStudent(Long id, int xp) {
        User u = new User();
        try {
            Field f = User.class.getDeclaredField("id");
            f.setAccessible(true);
            f.set(u, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        u.setRole(Role.STUDENT);
        u.setXp(xp);
        return u;
    }
}
