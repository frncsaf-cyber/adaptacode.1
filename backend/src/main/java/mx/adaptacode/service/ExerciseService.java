package mx.adaptacode.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.ExerciseSummaryDto;
import mx.adaptacode.dto.CourseDtos.RecommendationDto;
import mx.adaptacode.dto.CourseDtos.TopicRoadmapDto;
import mx.adaptacode.dto.ExerciseDtos.*;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentExerciseProgressRepository progressRepository;
    private final AttemptRepository attemptRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final LessonCompletionRepository lessonCompletionRepository;
    private final LessonAttemptRepository lessonAttemptRepository;
    private final AdaptiveEngineService adaptiveEngineService;
    private final TutorService tutorService;
    private final ObjectMapper objectMapper;

    public ExerciseService(
            ExerciseRepository exerciseRepository,
            EnrollmentRepository enrollmentRepository,
            StudentExerciseProgressRepository progressRepository,
            AttemptRepository attemptRepository,
            UserRepository userRepository,
            CourseRepository courseRepository,
            LessonCompletionRepository lessonCompletionRepository,
            LessonAttemptRepository lessonAttemptRepository,
            AdaptiveEngineService adaptiveEngineService,
            TutorService tutorService,
            ObjectMapper objectMapper
    ) {
        this.exerciseRepository = exerciseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.progressRepository = progressRepository;
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.lessonCompletionRepository = lessonCompletionRepository;
        this.lessonAttemptRepository = lessonAttemptRepository;
        this.adaptiveEngineService = adaptiveEngineService;
        this.tutorService = tutorService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public ExerciseDetailDto getExercise(Long studentId, Long exerciseId) {
        Exercise ex = loadAuthorizedExercise(studentId, exerciseId);
        StudentExerciseProgress prog = progressRepository.findByStudentIdAndExerciseId(studentId, exerciseId)
                .orElse(null);

        return new ExerciseDetailDto(
                ex.getId(),
                ex.getTopic().getCourse().getId(),
                ex.getTopic().getSlug(),
                ex.getTopic().getTitle(),
                ex.getSlug(),
                ex.getTitle(),
                ex.getDifficulty(),
                ex.getFnName(),
                ex.getPrompt(),
                ex.getStarterCode(),
                prog != null && prog.getDraftCode() != null ? prog.getDraftCode() : ex.getStarterCode(),
                ex.getCasesJson(),
                prog != null ? prog.getHintsUsed() : 0,
                prog != null && Boolean.TRUE.equals(prog.getIsSolved())
        );
    }

    @Transactional
    public void saveDraft(Long studentId, Long exerciseId, DraftRequest req) {
        Exercise ex = loadAuthorizedExercise(studentId, exerciseId);
        User student = userRepository.getReferenceById(studentId);
        StudentExerciseProgress prog = getOrCreateProgress(student, ex);
        prog.setDraftCode(req.code());
        progressRepository.save(prog);
    }

    @Transactional
    public SubmitAttemptResponse submitAttempt(Long studentId, Long exerciseId, SubmitAttemptRequest req) {
        Exercise ex = loadAuthorizedExercise(studentId, exerciseId);
        Course course = ex.getTopic().getCourse();
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        List<CaseResultDto> results = req.results() != null ? req.results() : List.of();
        int totalCases = results.size();
        int passedCases = (int) results.stream().filter(CaseResultDto::passed).count();
        boolean passed = !req.timedOut() && req.fatalError() == null && totalCases > 0 && passedCases == totalCases;

        String errorCategory = passed ? null : tutorService.classifyError(req);
        String diagnosis = tutorService.diagnoseAttempt(ex, req);

        StudentExerciseProgress prog = getOrCreateProgress(student, ex);
        prog.setDraftCode(req.submittedCode());
        prog.setAttemptsCount(prog.getAttemptsCount() + 1);

        boolean firstSolve = false;
        int xpAwarded = 2;
        if (passed && !Boolean.TRUE.equals(prog.getIsSolved())) {
            firstSolve = true;
            prog.setIsSolved(true);
            prog.setFirstSolvedAt(LocalDateTime.now());
            int rawXp = 20 + 10 * ex.getDifficulty() - Math.min(10, prog.getHintsUsed() * 3);
            xpAwarded = Math.max(2, rawXp);
            prog.setBestXpAwarded(xpAwarded);
        }
        progressRepository.save(prog);

        student.setXp(student.getXp() + xpAwarded);
        adaptiveEngineService.updateStreak(student);
        userRepository.save(student);

        Attempt attempt = new Attempt();
        attempt.setStudent(student);
        attempt.setCourse(course);
        attempt.setExercise(ex);
        attempt.setSubmittedCode(req.submittedCode());
        attempt.setPassed(passed);
        attempt.setPassedCases(passedCases);
        attempt.setTotalCases(totalCases);
        attempt.setErrorCategory(errorCategory);
        attempt.setExecutionMs(req.executionMs());
        attempt.setXpAwarded(xpAwarded);
        try {
            attempt.setTestResultsJson(objectMapper.writeValueAsString(results));
        } catch (JsonProcessingException ignored) {
        }
        attempt = attemptRepository.save(attempt);

        tutorService.recordAttemptFeedback(student, ex, diagnosis);

        List<TopicRoadmapDto> roadmap = adaptiveEngineService.buildTopicRoadmap(studentId, course.getId());
        RecommendationDto nextRec = adaptiveEngineService.computeRecommendation(studentId, course, roadmap);
        int level = adaptiveEngineService.levelOf(student.getXp());

        return new SubmitAttemptResponse(
                attempt.getId(),
                passed,
                passedCases,
                totalCases,
                errorCategory,
                firstSolve,
                xpAwarded,
                student.getXp(),
                level,
                adaptiveEngineService.levelName(level),
                student.getCurrentStreak(),
                diagnosis,
                nextRec
        );
    }

    @Transactional(readOnly = true)
    public StudentProgressResponse getStudentProgress(Long studentId, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COURSE_NOT_FOUND", "Curso no encontrado."));
        if (!enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(courseId, studentId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED", "No estás inscrito en este curso.");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        List<Attempt> attempts = attemptRepository.findByStudentIdAndCourseIdOrderByCreatedAtAsc(studentId, course.getId());
        List<TopicRoadmapDto> roadmap = adaptiveEngineService.buildTopicRoadmap(studentId, courseId);

        int totalExercises = roadmap.stream().mapToInt(TopicRoadmapDto::totalCount).sum();
        long solvedCount = roadmap.stream().mapToInt(TopicRoadmapDto::solvedCount).sum();

        List<Double> rolling = new ArrayList<>();
        for (int i = 0; i < attempts.size(); i++) {
            int start = Math.max(0, i - 4);
            List<Attempt> window = attempts.subList(start, i + 1);
            double avg = window.stream().mapToDouble(a -> Boolean.TRUE.equals(a.getPassed()) ? 1.0 : 0.0).average().orElse(0.0);
            rolling.add(avg);
        }
        if (rolling.size() > 20) {
            rolling = rolling.subList(rolling.size() - 20, rolling.size());
        }

        List<TopicMasteryDto> topicMastery = roadmap.stream()
                .map(t -> new TopicMasteryDto(t.slug(), t.shortTitle(), t.mastery()))
                .toList();

        List<ErrorFrequencyDto> topErrors = attempts.stream()
                .filter(a -> a.getErrorCategory() != null && !a.getErrorCategory().isBlank())
                .collect(Collectors.groupingBy(Attempt::getErrorCategory, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new ErrorFrequencyDto(e.getKey(), e.getValue()))
                .toList();

        ZoneId zone;
        try {
            zone = ZoneId.of(student.getTimezone() != null ? student.getTimezone() : "America/Mexico_City");
        } catch (Exception e) {
            zone = ZoneId.of("America/Mexico_City");
        }
        final ZoneId userZone = zone;
        LocalDate today = LocalDate.now(userZone);
        Map<LocalDate, Long> countsByDay = attempts.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(userZone).toLocalDate(),
                        Collectors.counting()
                ));

        List<DailyActivityDto> activity = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            activity.add(new DailyActivityDto(day.toString(), countsByDay.getOrDefault(day, 0L)));
        }

        List<StudentExerciseProgress> exProgress = progressRepository.findByStudentIdAndExerciseTopicCourseId(studentId, courseId);
        List<LessonCompletion> lessonCompletions = lessonCompletionRepository.findByStudentId(studentId);
        List<LessonAttempt> lessonAttempts = lessonAttemptRepository.findByStudentIdOrderByStartedAtDesc(studentId);

        int todayPassedExercises = (int) attempts.stream()
                .filter(a -> Boolean.TRUE.equals(a.getPassed()))
                .filter(a -> a.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(userZone).toLocalDate().equals(today))
                .count();
        int todayLessons = (int) lessonCompletions.stream()
                .filter(c -> c.getCompletedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(userZone).toLocalDate().equals(today))
                .count();
        int todayActions = todayPassedExercises + todayLessons;

        int xp = student.getXp() != null ? student.getXp() : 0;
        int xpInLevel = xp % 150;
        int xpForNextLevel = 150;

        boolean hasSolvedWithoutHints = exProgress.stream()
                .anyMatch(p -> Boolean.TRUE.equals(p.getIsSolved()) && (p.getHintsUsed() == null || p.getHintsUsed() == 0));
        boolean hasBugHunter = exProgress.stream()
                .anyMatch(p -> Boolean.TRUE.equals(p.getIsSolved()) && p.getAttemptsCount() != null && p.getAttemptsCount() >= 2);
        boolean hasTopicMaster = roadmap.stream().anyMatch(TopicRoadmapDto::done);
        int streak = student.getCurrentStreak() != null ? student.getCurrentStreak() : 0;

        List<AchievementDto> achievements = List.of(
                new AchievementDto("FIRST_STEP", "Primer paso", "Completa tu primera lección o ejercicio.",
                        solvedCount >= 1 || !lessonCompletions.isEmpty()),
                new AchievementDto("NO_HINTS", "Sin red", "Resuelve un ejercicio sin usar pistas.",
                        hasSolvedWithoutHints),
                new AchievementDto("BUG_HUNTER", "Cazador de bugs", "Corrige un fallo y aprueba el ejercicio.",
                        hasBugHunter),
                new AchievementDto("STREAK_3", "Constancia", "Mantén una racha de 3 días seguidos.",
                        streak >= 3),
                new AchievementDto("LESSON_HALF", "Medio camino", "Completa al menos 3 lecciones.",
                        lessonCompletions.size() >= 3),
                new AchievementDto("TOPIC_MASTER", "Tema dominado", "Completa todos los ejercicios de un tema.",
                        hasTopicMaster)
        );

        ReviewSuggestionDto reviewSuggestion = buildReviewSuggestion(lessonAttempts, attempts, roadmap);

        return new StudentProgressResponse(
                attempts.size(),
                solvedCount,
                totalExercises,
                rolling,
                topicMastery,
                topErrors,
                activity,
                xpInLevel,
                xpForNextLevel,
                todayActions,
                1,
                achievements,
                reviewSuggestion
        );
    }

    private ReviewSuggestionDto buildReviewSuggestion(
            List<LessonAttempt> lessonAttempts,
            List<Attempt> attempts,
            List<TopicRoadmapDto> roadmap
    ) {
        for (LessonAttempt la : lessonAttempts) {
            if (!Boolean.TRUE.equals(la.getLesson().getIsActive())) continue;
            if (la.getStatus() == LessonAttemptStatus.FAILED) {
                return new ReviewSuggestionDto(
                        "LESSON",
                        la.getLesson().getId(),
                        la.getLesson().getTitle(),
                        "Perdiste tus vidas en esta lección. Repásala para reforzar los conceptos."
                );
            }
            if (la.getStatus() == LessonAttemptStatus.COMPLETED && la.getLivesRemaining() != null && la.getLivesRemaining() < 3) {
                return new ReviewSuggestionDto(
                        "LESSON",
                        la.getLesson().getId(),
                        la.getLesson().getTitle(),
                        "Tuviste algunos fallos en esta lección. Un repaso rápido te ayudará a dominarla."
                );
            }
        }

        Set<Long> solvedIds = roadmap.stream()
                .flatMap(t -> t.exercises().stream())
                .filter(ExerciseSummaryDto::solved)
                .map(ExerciseSummaryDto::id)
                .collect(Collectors.toSet());

        for (int i = attempts.size() - 1; i >= 0; i--) {
            Attempt a = attempts.get(i);
            if (!Boolean.TRUE.equals(a.getPassed()) && !solvedIds.contains(a.getExercise().getId())) {
                String cat = a.getErrorCategory() != null ? " (" + a.getErrorCategory() + ")" : "";
                return new ReviewSuggestionDto(
                        "EXERCISE",
                        a.getExercise().getId(),
                        a.getExercise().getTitle(),
                        "Tuviste un fallo reciente aquí" + cat + ". Inténtalo de nuevo con calma."
                );
            }
        }
        return null;
    }

    public Exercise loadAuthorizedExercise(Long studentId, Long exerciseId) {
        Exercise ex = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EXERCISE_NOT_FOUND", "Ejercicio no encontrado."));
        Long courseId = ex.getTopic().getCourse().getId();
        if (!enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(courseId, studentId, EnrollmentStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ENROLLED", "No estás inscrito en este curso.");
        }
        boolean unlocked = adaptiveEngineService.buildTopicRoadmap(studentId, courseId).stream()
                .filter(t -> t.id().equals(ex.getTopic().getId()))
                .findFirst()
                .map(TopicRoadmapDto::unlocked)
                .orElse(false);
        if (!unlocked) {
            throw new ApiException(HttpStatus.FORBIDDEN, "TOPIC_LOCKED",
                    "Debes completar los ejercicios del tema anterior para desbloquear este tema.");
        }
        return ex;
    }

    private StudentExerciseProgress getOrCreateProgress(User student, Exercise exercise) {
        return progressRepository.findByStudentIdAndExerciseId(student.getId(), exercise.getId())
                .orElseGet(() -> {
                    StudentExerciseProgress p = new StudentExerciseProgress();
                    p.setStudent(student);
                    p.setExercise(exercise);
                    return p;
                });
    }
}
