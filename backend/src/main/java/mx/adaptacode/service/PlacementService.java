package mx.adaptacode.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.PlacementDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PlacementService {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final PlacementQuestionRepository questionRepository;
    private final PlacementResultRepository resultRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public PlacementService(
            PlacementQuestionRepository questionRepository,
            PlacementResultRepository resultRepository,
            EnrollmentRepository enrollmentRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.questionRepository = questionRepository;
        this.resultRepository = resultRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PlacementStatusResponse getStatus(Long studentId) {
        boolean enrolled = enrollmentRepository.existsByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE);
        return resultRepository.findByStudentId(studentId)
                .map(r -> new PlacementStatusResponse(
                        enrolled,
                        true,
                        r.getScore(),
                        r.getTotalQuestions(),
                        r.getLevel(),
                        r.getLevel().label(),
                        r.getCompletedAt()
                ))
                .orElseGet(() -> new PlacementStatusResponse(enrolled, false, null, null, null, null, null));
    }

    @Transactional(readOnly = true)
    public List<PlacementQuestionDto> getQuestions(Long studentId) {
        ensureEligibleForPlacement(studentId);
        List<PlacementQuestion> questions = questionRepository.findByIsActiveTrueOrderByOrderIndexAsc();
        List<PlacementQuestionDto> dtos = new ArrayList<>();
        for (PlacementQuestion q : questions) {
            List<String> options = new ArrayList<>(parseOptions(q.getOptionsJson()));
            Collections.shuffle(options);
            dtos.add(new PlacementQuestionDto(
                    q.getId(),
                    q.getDifficulty(),
                    q.getPrompt(),
                    q.getCodeSnippet(),
                    options
            ));
        }
        return dtos;
    }

    @Transactional
    public PlacementResultDto submit(Long studentId, SubmitPlacementRequest req) {
        ensureEligibleForPlacement(studentId);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        List<PlacementQuestion> questions = questionRepository.findByIsActiveTrueOrderByOrderIndexAsc();
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "NO_QUESTIONS", "No hay preguntas de prueba de nivel disponibles.");
        }

        Map<Long, String> submitted = new HashMap<>();
        for (PlacementAnswerItem item : req.answers()) {
            if (submitted.containsKey(item.questionId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_ANSWER", "No envíes respuestas duplicadas para la misma pregunta.");
            }
            submitted.put(item.questionId(), item.selectedOption());
        }

        if (submitted.size() != questions.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INCOMPLETE_TEST",
                    "Debes responder las " + questions.size() + " preguntas antes de finalizar.");
        }

        int score = 0;
        List<Map<String, Object>> recorded = new ArrayList<>();
        for (PlacementQuestion q : questions) {
            if (!submitted.containsKey(q.getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_QUESTION", "Una pregunta enviada no pertenece a la prueba.");
            }
            String chosen = submitted.get(q.getId());
            boolean correct = isOptionMatch(chosen, q.getCorrectOption());
            if (correct) {
                score++;
            }
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("questionId", q.getId());
            entry.put("selectedOption", chosen);
            entry.put("correct", correct);
            recorded.add(entry);
        }

        CourseLevel level = CourseLevel.fromPlacementScore(score);
        PlacementResult result = new PlacementResult();
        result.setStudent(student);
        result.setScore(score);
        result.setTotalQuestions(questions.size());
        result.setLevel(level);
        try {
            result.setAnswersJson(objectMapper.writeValueAsString(recorded));
        } catch (JsonProcessingException e) {
            result.setAnswersJson("[]");
        }
        result = resultRepository.save(result);

        return new PlacementResultDto(
                result.getScore(),
                result.getTotalQuestions(),
                result.getLevel(),
                result.getLevel().label(),
                result.getCompletedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<PendingStudentDto> listPendingStudents(Long teacherId) {
        List<Course> teacherCourses = courseRepository.findByTeacherIdAndIsActiveTrueOrderByCreatedAtDesc(teacherId);
        Map<CourseLevel, Course> suggestedByLevel = new EnumMap<>(CourseLevel.class);
        for (Course c : teacherCourses) {
            CourseLevel lvl = c.getLevel() != null ? c.getLevel() : CourseLevel.LOW;
            suggestedByLevel.putIfAbsent(lvl, c);
        }

        return resultRepository.findPendingStudents().stream()
                .map(pr -> {
                    Course suggested = suggestedByLevel.get(pr.getLevel());
                    return new PendingStudentDto(
                            pr.getStudent().getId(),
                            pr.getStudent().getFullName(),
                            pr.getScore(),
                            pr.getTotalQuestions(),
                            pr.getLevel(),
                            pr.getLevel().label(),
                            suggested != null ? suggested.getId() : null,
                            suggested != null ? suggested.getTitle() : null,
                            pr.getCompletedAt()
                    );
                })
                .toList();
    }

    @Transactional
    public void assignStudentToCourse(Long teacherId, Long courseId, Long studentId) {
        Course course = courseRepository.findById(courseId)
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Curso no encontrado."));
        if (!course.getTeacher().getId().equals(teacherId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "No eres el docente titular de este curso.");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));
        if (student.getRole() != Role.STUDENT || !Boolean.TRUE.equals(student.getIsActive())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STUDENT", "Solo se pueden asignar cuentas activas de estudiante.");
        }
        if (enrollmentRepository.existsByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ENROLLED", "Este alumno ya está asignado a una clase.");
        }
        if (!resultRepository.existsByStudentId(studentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "PLACEMENT_REQUIRED",
                    "Solo se pueden asignar alumnos que ya completaron la prueba de nivel.");
        }

        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentId(courseId, studentId)
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setCourse(course);
                    e.setStudent(student);
                    return e;
                });
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(enrollment);
    }

    private void ensureEligibleForPlacement(Long studentId) {
        if (enrollmentRepository.existsByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ENROLLED",
                    "Ya estás inscrito en una clase, no necesitas hacer la prueba de nivel.");
        }
        if (resultRepository.existsByStudentId(studentId)) {
            throw new ApiException(HttpStatus.CONFLICT, "PLACEMENT_ALREADY_COMPLETED",
                    "Ya completaste tu prueba de nivel.");
        }
    }

    static boolean isOptionMatch(String chosen, String correct) {
        if (chosen == null || correct == null) {
            return false;
        }
        return chosen.trim().equals(correct.trim());
    }

    private List<String> parseOptions(String json) {
        try {
            return objectMapper.readValue(json, STRING_LIST);
        } catch (Exception e) {
            return List.of();
        }
    }
}
