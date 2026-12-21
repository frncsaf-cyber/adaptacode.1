package mx.adaptacode.service;

import mx.adaptacode.dto.CourseDtos.TopicRoadmapDto;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.AttemptRepository;
import mx.adaptacode.repository.CourseRepository;
import mx.adaptacode.repository.EnrollmentRepository;
import mx.adaptacode.repository.TopicRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class TeacherDashboardService {

    private static final Map<String, Integer> STATUS_ORDER = Map.of(
            "AT_RISK", 0,
            "ATTENTION", 1,
            "INACTIVE", 2,
            "ON_TRACK", 3
    );

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TopicRepository topicRepository;
    private final AttemptRepository attemptRepository;
    private final AdaptiveEngineService adaptiveEngineService;

    public TeacherDashboardService(
            CourseRepository courseRepository,
            EnrollmentRepository enrollmentRepository,
            TopicRepository topicRepository,
            AttemptRepository attemptRepository,
            AdaptiveEngineService adaptiveEngineService
    ) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.topicRepository = topicRepository;
        this.attemptRepository = attemptRepository;
        this.adaptiveEngineService = adaptiveEngineService;
    }

    @Transactional(readOnly = true)
    public TeacherDashboardResponse getDashboard(Long teacherId, Long courseId) {
        Course course = verifyTeacherCourse(teacherId, courseId);
        List<Enrollment> enrollments = enrollmentRepository.findByCourseIdAndStatus(courseId, EnrollmentStatus.ACTIVE);
        List<Topic> topics = topicRepository.findByCourseIdOrderByOrderIndexAsc(courseId);
        List<Attempt> allAttempts = attemptRepository.findByCourseIdOrderByCreatedAtAsc(courseId);

        Map<Long, List<Attempt>> attemptsByStudent = new HashMap<>();
        for (Attempt a : allAttempts) {
            attemptsByStudent.computeIfAbsent(a.getStudent().getId(), k -> new ArrayList<>()).add(a);
        }

        List<StudentStatusRowDto> rows = new ArrayList<>();
        for (Enrollment enrollment : enrollments) {
            User student = enrollment.getStudent();
            List<TopicRoadmapDto> roadmap = adaptiveEngineService.buildTopicRoadmap(student.getId(), courseId);
            TopicRoadmapDto currentTopic = roadmap.stream()
                    .filter(t -> t.unlocked() && !t.done())
                    .findFirst()
                    .orElse(roadmap.isEmpty() ? null : roadmap.get(roadmap.size() - 1));

            int solvedCount = roadmap.stream().mapToInt(TopicRoadmapDto::solvedCount).sum();
            int totalExercises = roadmap.stream().mapToInt(TopicRoadmapDto::totalCount).sum();

            List<Attempt> stAttempts = attemptsByStudent.getOrDefault(student.getId(), List.of());
            Double accuracy = adaptiveEngineService.averageRecent(stAttempts, 20);

            Integer daysIdle = computeDaysIdle(student);
            String status = "INACTIVE";
            String alertReason = null;
            if (accuracy != null) {
                boolean idleHigh = daysIdle != null && daysIdle >= 4;
                boolean accLow = accuracy < 0.55;
                if (idleHigh || accLow) {
                    status = "AT_RISK";
                    StringBuilder reason = new StringBuilder();
                    if (idleHigh) reason.append(daysIdle).append(" días sin actividad");
                    if (idleHigh && accLow) reason.append(" y ");
                    if (accLow) reason.append(Math.round(accuracy * 100)).append("% de precisión");
                    alertReason = reason.toString();
                } else if (accuracy < 0.70 || (daysIdle != null && daysIdle >= 2)) {
                    status = "ATTENTION";
                    alertReason = accuracy < 0.70
                            ? Math.round(accuracy * 100) + "% de precisión"
                            : daysIdle + " días sin actividad";
                } else {
                    status = "ON_TRACK";
                }
            }

            Map<String, Double> masteryMap = new LinkedHashMap<>();
            for (TopicRoadmapDto t : roadmap) {
                masteryMap.put(t.slug(), t.mastery());
            }

            rows.add(new StudentStatusRowDto(
                    student.getId(),
                    student.getFullName(),
                    student.getEmail(),
                    currentTopic != null ? currentTopic.shortTitle() : "—",
                    solvedCount,
                    totalExercises,
                    accuracy,
                    daysIdle,
                    status,
                    alertReason,
                    masteryMap
            ));
        }

        rows.sort(Comparator
                .comparingInt((StudentStatusRowDto r) -> STATUS_ORDER.getOrDefault(r.status(), 9))
                .thenComparing(StudentStatusRowDto::fullName));

        List<StudentStatusRowDto> activeRows = rows.stream().filter(r -> r.accuracy() != null).toList();
        Double groupAccuracy = activeRows.isEmpty() ? null
                : activeRows.stream().mapToDouble(StudentStatusRowDto::accuracy).average().orElse(0.0);
        int totalSolved = rows.stream().mapToInt(StudentStatusRowDto::solvedCount).sum();
        int atRiskCount = (int) rows.stream().filter(r -> "AT_RISK".equals(r.status())).count();

        HardestTopicDto hardest = topics.stream()
                .map(topic -> {
                    List<Double> values = rows.stream()
                            .map(r -> r.topicMastery().get(topic.getSlug()))
                            .filter(Objects::nonNull)
                            .toList();
                    if (values.isEmpty()) return null;
                    double avg = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                    return new HardestTopicDto(topic.getSlug(), topic.getShortTitle(), avg);
                })
                .filter(Objects::nonNull)
                .min(Comparator.comparingDouble(HardestTopicDto::averageMastery))
                .orElse(null);

        TeacherSummaryDto summary = new TeacherSummaryDto(
                rows.size(),
                activeRows.size(),
                groupAccuracy,
                totalSolved,
                atRiskCount,
                hardest
        );

        return new TeacherDashboardResponse(course.getId(), course.getTitle(), course.getJoinCode(), summary, rows);
    }

    @Transactional(readOnly = true)
    public String exportCsv(Long teacherId, Long courseId) {
        TeacherDashboardResponse dashboard = getDashboard(teacherId, courseId);
        StringBuilder csv = new StringBuilder();
        csv.append("estudiante,correo,tema_actual,resueltos,total_ejercicios,precision_pct,dias_inactivo,estado,alerta\n");
        for (StudentStatusRowDto s : dashboard.students()) {
            String accPct = s.accuracy() != null ? String.valueOf(Math.round(s.accuracy() * 100)) : "";
            String idle = s.daysIdle() != null ? String.valueOf(s.daysIdle()) : "";
            csv.append(csvField(s.fullName())).append(',')
               .append(csvField(s.email())).append(',')
               .append(csvField(s.currentTopic())).append(',')
               .append(s.solvedCount()).append(',')
               .append(s.totalExercises()).append(',')
               .append(accPct).append(',')
               .append(idle).append(',')
               .append(csvField(s.status())).append(',')
               .append(csvField(s.alertReason() != null ? s.alertReason() : ""))
               .append('\n');
        }
        return csv.toString();
    }

    private Course verifyTeacherCourse(Long teacherId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Curso no encontrado."));
        if (!course.getTeacher().getId().equals(teacherId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "No eres el docente titular de este curso.");
        }
        return course;
    }

    private Integer computeDaysIdle(User student) {
        if (student.getLastActivityDate() == null) return null;
        ZoneId zone;
        try {
            zone = ZoneId.of(student.getTimezone() != null ? student.getTimezone() : "America/Mexico_City");
        } catch (Exception e) {
            zone = ZoneId.of("America/Mexico_City");
        }
        long days = ChronoUnit.DAYS.between(student.getLastActivityDate(), LocalDate.now(zone));
        return (int) Math.max(0, days);
    }

    private String csvField(String raw) {
        String safe = raw == null ? "" : raw;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
