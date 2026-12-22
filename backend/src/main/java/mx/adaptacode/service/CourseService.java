package mx.adaptacode.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.CourseRepository;
import mx.adaptacode.repository.EnrollmentRepository;
import mx.adaptacode.repository.ExerciseRepository;
import mx.adaptacode.repository.TopicRepository;
import mx.adaptacode.repository.UserRepository;
import mx.adaptacode.security.UserPrincipal;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class CourseService {

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final ExerciseRepository exerciseRepository;
    private final AdaptiveEngineService adaptiveEngineService;
    private final ObjectMapper objectMapper;

    public CourseService(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            TopicRepository topicRepository,
            ExerciseRepository exerciseRepository,
            AdaptiveEngineService adaptiveEngineService,
            ObjectMapper objectMapper
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.topicRepository = topicRepository;
        this.exerciseRepository = exerciseRepository;
        this.adaptiveEngineService = adaptiveEngineService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public CourseSummaryDto createCourse(Long teacherId, CreateCourseRequest req) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Docente no encontrado."));

        AdaptiveConfig cfg = req.adaptiveConfig() != null ? req.adaptiveConfig() : AdaptiveConfig.defaults();
        String cfgJson;
        try {
            cfgJson = objectMapper.writeValueAsString(cfg);
        } catch (JsonProcessingException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CONFIG", "Configuración adaptativa inválida.");
        }

        Course course = new Course();
        course.setTitle(req.title().trim());
        course.setDescription(req.description());
        course.setLevel(req.level() != null ? req.level() : CourseLevel.LOW);
        course.setTeacher(teacher);
        course.setSlug(generateUniqueSlug(req.title()));
        course.setJoinCode(generateJoinCode());
        course.setAdaptiveConfigJson(cfgJson);
        course = courseRepository.save(course);
        cloneCurriculum(course);

        return toSummary(course);
    }

    @Transactional
    public CourseSummaryDto updateCourseLevel(Long teacherId, Long courseId, CourseLevel level) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Curso no encontrado."));
        if (!course.getTeacher().getId().equals(teacherId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "No eres el docente titular de este curso.");
        }
        course.setLevel(level);
        course = courseRepository.save(course);
        return toSummary(course);
    }

    /**
     * Un curso nuevo nace con el mismo temario (temas y ejercicios) del primer curso que ya lo tenga,
     * es decir, el curso semilla. Sin esto el estudiante vería una ruta vacía.
     */
    private void cloneCurriculum(Course target) {
        Course template = courseRepository.findAll(Sort.by("id")).stream()
                .filter(c -> !c.getId().equals(target.getId()))
                .filter(c -> !topicRepository.findByCourseIdOrderByOrderIndexAsc(c.getId()).isEmpty())
                .findFirst()
                .orElse(null);
        if (template == null) {
            return;
        }
        for (Topic src : topicRepository.findByCourseIdOrderByOrderIndexAsc(template.getId())) {
            Topic topic = new Topic();
            topic.setCourse(target);
            topic.setSlug(src.getSlug());
            topic.setTitle(src.getTitle());
            topic.setShortTitle(src.getShortTitle());
            topic.setOrderIndex(src.getOrderIndex());
            topic = topicRepository.save(topic);
            for (Exercise e : exerciseRepository.findByTopicIdAndIsActiveTrueOrderByOrderIndexAsc(src.getId())) {
                Exercise copy = new Exercise();
                copy.setTopic(topic);
                copy.setSlug(e.getSlug());
                copy.setTitle(e.getTitle());
                copy.setDifficulty(e.getDifficulty());
                copy.setFnName(e.getFnName());
                copy.setPrompt(e.getPrompt());
                copy.setStarterCode(e.getStarterCode());
                copy.setCasesJson(e.getCasesJson());
                copy.setHintsJson(e.getHintsJson());
                copy.setOrderIndex(e.getOrderIndex());
                exerciseRepository.save(copy);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<CourseSummaryDto> listMyCourses(UserPrincipal principal) {
        if (principal.role() == Role.TEACHER || principal.role() == Role.ADMIN) {
            return courseRepository.findByTeacherIdAndIsActiveTrueOrderByCreatedAtDesc(principal.id()).stream()
                    .map(this::toSummary)
                    .toList();
        }
        return enrollmentRepository.findByStudentIdAndStatus(principal.id(), EnrollmentStatus.ACTIVE).stream()
                .map(Enrollment::getCourse)
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .map(this::toSummary)
                .toList();
    }

    @Transactional
    public CourseSummaryDto joinCourse(Long studentId, JoinCourseRequest req) {
        Course course = courseRepository.findByJoinCodeIgnoreCase(req.joinCode().trim())
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND",
                        "No se encontró ningún curso activo con ese código."));

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentId(course.getId(), studentId)
                .orElseGet(() -> {
                    Enrollment e = new Enrollment();
                    e.setCourse(course);
                    e.setStudent(student);
                    return e;
                });
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(enrollment);

        return toSummary(course);
    }

    @Transactional(readOnly = true)
    public RoadmapResponse getRoadmap(Long studentId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Curso no encontrado."));

        if (!enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(courseId, studentId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED", "No estás inscrito en este curso.");
        }

        List<TopicRoadmapDto> roadmap = adaptiveEngineService.buildTopicRoadmap(studentId, courseId);
        RecommendationDto rec = adaptiveEngineService.computeRecommendation(studentId, course, roadmap);
        return new RoadmapResponse(course.getId(), course.getTitle(), rec, roadmap);
    }

    private CourseSummaryDto toSummary(Course c) {
        CourseLevel level = c.getLevel() != null ? c.getLevel() : CourseLevel.LOW;
        return new CourseSummaryDto(
                c.getId(),
                c.getSlug(),
                c.getTitle(),
                c.getDescription(),
                c.getLanguage(),
                level,
                level.label(),
                c.getJoinCode(),
                c.getTeacher().getFullName()
        );
    }

    private String generateJoinCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder("AC-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (courseRepository.findByJoinCodeIgnoreCase(code).isPresent());
        return code;
    }

    private String generateUniqueSlug(String title) {
        String normalized = Normalizer.normalize(title, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.isBlank()) normalized = "curso";
        String candidate = normalized;
        int suffix = 2;
        while (courseRepository.findBySlug(candidate).isPresent()) {
            candidate = normalized + "-" + suffix++;
        }
        return candidate;
    }
}
