package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.PlacementDtos.*;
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

class PlacementServiceTest {

    private final PlacementQuestionRepository questionRepo = mock(PlacementQuestionRepository.class);
    private final PlacementResultRepository resultRepo = mock(PlacementResultRepository.class);
    private final EnrollmentRepository enrollmentRepo = mock(EnrollmentRepository.class);
    private final CourseRepository courseRepo = mock(CourseRepository.class);
    private final UserRepository userRepo = mock(UserRepository.class);
    private final PlacementService service = new PlacementService(
            questionRepo, resultRepo, enrollmentRepo, courseRepo, userRepo, new ObjectMapper()
    );

    @Test
    void scoreThresholdsMapToExpectedLevels() {
        assertEquals(CourseLevel.LOW, CourseLevel.fromPlacementScore(0));
        assertEquals(CourseLevel.LOW, CourseLevel.fromPlacementScore(4));
        assertEquals(CourseLevel.MEDIUM, CourseLevel.fromPlacementScore(5));
        assertEquals(CourseLevel.MEDIUM, CourseLevel.fromPlacementScore(7));
        assertEquals(CourseLevel.HIGH, CourseLevel.fromPlacementScore(8));
        assertEquals(CourseLevel.HIGH, CourseLevel.fromPlacementScore(10));
    }

    @Test
    void rejectsEnrolledStudentFromTakingPlacement() {
        when(enrollmentRepo.existsByStudentIdAndStatus(10L, EnrollmentStatus.ACTIVE)).thenReturn(true);
        ApiException ex = assertThrows(ApiException.class, () -> service.getQuestions(10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("ALREADY_ENROLLED", ex.getCode());
    }

    @Test
    void rejectsDuplicatePlacementAttempt() {
        when(enrollmentRepo.existsByStudentIdAndStatus(10L, EnrollmentStatus.ACTIVE)).thenReturn(false);
        when(resultRepo.existsByStudentId(10L)).thenReturn(true);
        ApiException ex = assertThrows(ApiException.class, () -> service.getQuestions(10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("PLACEMENT_ALREADY_COMPLETED", ex.getCode());
    }

    @Test
    void gradesByOptionTextAndSavesLevel() {
        User student = new User();
        setId(student, 10L);
        student.setRole(Role.STUDENT);

        PlacementQuestion q1 = makeQuestion(1L, PlacementDifficulty.EASY, "[\"8\",\"5\"]", "8");
        PlacementQuestion q2 = makeQuestion(2L, PlacementDifficulty.EASY, "[\"string\",\"number\"]", "string");

        when(enrollmentRepo.existsByStudentIdAndStatus(10L, EnrollmentStatus.ACTIVE)).thenReturn(false);
        when(resultRepo.existsByStudentId(10L)).thenReturn(false);
        when(userRepo.findById(10L)).thenReturn(Optional.of(student));
        when(questionRepo.findByIsActiveTrueOrderByOrderIndexAsc()).thenReturn(List.of(q1, q2));
        when(resultRepo.save(any(PlacementResult.class))).thenAnswer(inv -> inv.getArgument(0));

        PlacementResultDto res = service.submit(10L, new SubmitPlacementRequest(List.of(
                new PlacementAnswerItem(1L, "8"),
                new PlacementAnswerItem(2L, "number")
        )));

        assertEquals(1, res.score());
        assertEquals(2, res.totalQuestions());
        assertEquals(CourseLevel.LOW, res.level());
    }

    @Test
    void teacherCannotAssignStudentToAnotherTeachersCourse() {
        User owner = new User();
        setId(owner, 1L);
        Course course = new Course();
        setId(course, 99L);
        course.setTeacher(owner);
        course.setIsActive(true);

        when(courseRepo.findById(99L)).thenReturn(Optional.of(course));

        ApiException ex = assertThrows(ApiException.class, () -> service.assignStudentToCourse(2L, 99L, 10L));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void teacherCannotAssignStudentWithoutPlacementResult() {
        User owner = new User();
        setId(owner, 1L);
        Course course = new Course();
        setId(course, 99L);
        course.setTeacher(owner);
        course.setIsActive(true);

        User student = new User();
        setId(student, 10L);
        student.setRole(Role.STUDENT);
        student.setIsActive(true);

        when(courseRepo.findById(99L)).thenReturn(Optional.of(course));
        when(userRepo.findById(10L)).thenReturn(Optional.of(student));
        when(enrollmentRepo.existsByStudentIdAndStatus(10L, EnrollmentStatus.ACTIVE)).thenReturn(false);
        when(resultRepo.existsByStudentId(10L)).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> service.assignStudentToCourse(1L, 99L, 10L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertEquals("PLACEMENT_REQUIRED", ex.getCode());
        verify(enrollmentRepo, never()).save(any());
    }

    @Test
    void pendingStudentsSuggestsMatchingCourseOrNullWhenMissing() {
        User teacher = new User();
        setId(teacher, 1L);

        Course lowCourse = new Course();
        setId(lowCourse, 100L);
        lowCourse.setTitle("JS Básico");
        lowCourse.setLevel(CourseLevel.LOW);
        lowCourse.setTeacher(teacher);

        User s1 = new User();
        setId(s1, 11L);
        s1.setFullName("Ana Pérez");
        PlacementResult pr1 = new PlacementResult();
        pr1.setStudent(s1);
        pr1.setScore(3);
        pr1.setTotalQuestions(10);
        pr1.setLevel(CourseLevel.LOW);

        User s2 = new User();
        setId(s2, 12L);
        s2.setFullName("Luis Gómez");
        PlacementResult pr2 = new PlacementResult();
        pr2.setStudent(s2);
        pr2.setScore(9);
        pr2.setTotalQuestions(10);
        pr2.setLevel(CourseLevel.HIGH);

        when(courseRepo.findByTeacherIdAndIsActiveTrueOrderByCreatedAtDesc(1L)).thenReturn(List.of(lowCourse));
        when(resultRepo.findPendingStudents()).thenReturn(List.of(pr1, pr2));

        List<PendingStudentDto> pending = service.listPendingStudents(1L);
        assertEquals(2, pending.size());
        assertEquals(100L, pending.get(0).suggestedCourseId());
        assertNull(pending.get(1).suggestedCourseId());
    }

    private PlacementQuestion makeQuestion(Long id, PlacementDifficulty diff, String optionsJson, String correct) {
        PlacementQuestion q = new PlacementQuestion();
        q.setId(id);
        q.setDifficulty(diff);
        q.setPrompt("Pregunta " + id);
        q.setOptionsJson(optionsJson);
        q.setCorrectOption(correct);
        q.setOrderIndex(id.intValue());
        return q;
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
