package mx.adaptacode.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.CourseDtos.AdaptiveConfig;
import mx.adaptacode.dto.CourseDtos.ExerciseSummaryDto;
import mx.adaptacode.dto.CourseDtos.RecommendationDto;
import mx.adaptacode.dto.CourseDtos.TopicRoadmapDto;
import mx.adaptacode.entity.Attempt;
import mx.adaptacode.entity.Course;
import mx.adaptacode.entity.Exercise;
import mx.adaptacode.entity.StudentExerciseProgress;
import mx.adaptacode.entity.Topic;
import mx.adaptacode.entity.User;
import mx.adaptacode.repository.AttemptRepository;
import mx.adaptacode.repository.ExerciseRepository;
import mx.adaptacode.repository.StudentExerciseProgressRepository;
import mx.adaptacode.repository.TopicRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdaptiveEngineService {

    private static final List<String> LEVEL_NAMES = List.of(
            "Inicial", "Básico", "Intermedio", "Avanzado", "Experto"
    );

    private final TopicRepository topicRepository;
    private final ExerciseRepository exerciseRepository;
    private final StudentExerciseProgressRepository progressRepository;
    private final AttemptRepository attemptRepository;
    private final ObjectMapper objectMapper;

    public AdaptiveEngineService(
            TopicRepository topicRepository,
            ExerciseRepository exerciseRepository,
            StudentExerciseProgressRepository progressRepository,
            AttemptRepository attemptRepository,
            ObjectMapper objectMapper
    ) {
        this.topicRepository = topicRepository;
        this.exerciseRepository = exerciseRepository;
        this.progressRepository = progressRepository;
        this.attemptRepository = attemptRepository;
        this.objectMapper = objectMapper;
    }

    public int levelOf(int xp) {
        return (xp / 150) + 1;
    }

    public String levelName(int level) {
        int idx = Math.min(Math.max(level - 1, 0), LEVEL_NAMES.size() - 1);
        return LEVEL_NAMES.get(idx);
    }

    public AdaptiveConfig parseConfig(Course course) {
        try {
            if (course.getAdaptiveConfigJson() != null && !course.getAdaptiveConfigJson().isBlank()) {
                return objectMapper.readValue(course.getAdaptiveConfigJson(), AdaptiveConfig.class);
            }
        } catch (Exception ignored) {
        }
        return AdaptiveConfig.defaults();
    }

    public void updateStreak(User user) {
        ZoneId zone;
        try {
            zone = ZoneId.of(user.getTimezone() != null ? user.getTimezone() : "America/Mexico_City");
        } catch (Exception e) {
            zone = ZoneId.of("America/Mexico_City");
        }
        LocalDate today = LocalDate.now(zone);
        LocalDate last = user.getLastActivityDate();
        if (last == null) {
            user.setCurrentStreak(1);
        } else if (last.equals(today.minusDays(1))) {
            user.setCurrentStreak(user.getCurrentStreak() + 1);
        } else if (!last.equals(today)) {
            user.setCurrentStreak(1);
        }
        user.setLastActivityDate(today);
    }

    public List<TopicRoadmapDto> buildTopicRoadmap(Long studentId, Long courseId) {
        List<Topic> topics = topicRepository.findByCourseIdOrderByOrderIndexAsc(courseId);
        List<Exercise> allExercises = exerciseRepository
                .findByTopicCourseIdAndIsActiveTrueOrderByTopicOrderIndexAscOrderIndexAsc(courseId);
        Map<Long, List<Exercise>> exercisesByTopic = allExercises.stream()
                .collect(Collectors.groupingBy(e -> e.getTopic().getId(), LinkedHashMap::new, Collectors.toList()));

        Set<Long> solvedIds = progressRepository.findByStudentIdAndExerciseTopicCourseId(studentId, courseId).stream()
                .filter(p -> Boolean.TRUE.equals(p.getIsSolved()))
                .map(p -> p.getExercise().getId())
                .collect(Collectors.toSet());

        List<Attempt> attempts = attemptRepository.findByStudentIdAndCourseIdOrderByCreatedAtAsc(studentId, courseId);
        Map<Long, List<Attempt>> attemptsByTopic = attempts.stream()
                .collect(Collectors.groupingBy(a -> a.getExercise().getTopic().getId()));

        List<TopicRoadmapDto> result = new ArrayList<>();
        boolean prevDone = true;
        for (Topic topic : topics) {
            List<Exercise> topicExercises = exercisesByTopic.getOrDefault(topic.getId(), List.of());
            List<ExerciseSummaryDto> exDtos = topicExercises.stream()
                    .map(e -> new ExerciseSummaryDto(
                            e.getId(),
                            e.getSlug(),
                            e.getTitle(),
                            e.getDifficulty(),
                            solvedIds.contains(e.getId())
                    ))
                    .toList();

            int solvedCount = (int) exDtos.stream().filter(ExerciseSummaryDto::solved).count();
            int totalCount = exDtos.size();
            boolean unlocked = prevDone;
            boolean done = totalCount > 0 && solvedCount == totalCount;
            prevDone = prevDone && done;

            List<Attempt> topicAttempts = attemptsByTopic.getOrDefault(topic.getId(), List.of());
            Double mastery = averageRecent(topicAttempts, 10);

            result.add(new TopicRoadmapDto(
                    topic.getId(),
                    topic.getSlug(),
                    topic.getTitle(),
                    topic.getShortTitle(),
                    unlocked,
                    done,
                    mastery,
                    solvedCount,
                    totalCount,
                    exDtos
            ));
        }
        return result;
    }

    public RecommendationDto computeRecommendation(Long studentId, Course course, List<TopicRoadmapDto> roadmap) {
        Optional<TopicRoadmapDto> currentOpt = roadmap.stream()
                .filter(t -> t.unlocked() && !t.done())
                .findFirst();
        if (currentOpt.isEmpty()) {
            return new RecommendationDto(
                    "DONE",
                    null,
                    null,
                    null,
                    null,
                    "Completaste todos los ejercicios del curso."
            );
        }

        TopicRoadmapDto current = currentOpt.get();
        int currentIndex = roadmap.indexOf(current);
        AdaptiveConfig cfg = parseConfig(course);

        List<Attempt> courseAttempts = attemptRepository.findByStudentIdAndCourseIdOrderByCreatedAtAsc(studentId, course.getId());
        List<Attempt> topicAttempts = courseAttempts.stream()
                .filter(a -> a.getExercise().getTopic().getId().equals(current.id()))
                .toList();

        List<ExerciseSummaryDto> pending = current.exercises().stream()
                .filter(e -> !e.solved())
                .toList();

        // 1. Repaso si precisión reciente en tema actual cae bajo el umbral
        int reviewWindowSize = Math.min(cfg.reviewWindow(), topicAttempts.size());
        if (currentIndex > 0 && reviewWindowSize >= cfg.reviewMinAttempts()) {
            Double recentAcc = averageRecent(topicAttempts, cfg.reviewWindow());
            if (recentAcc != null && recentAcc < cfg.reviewThreshold()) {
                TopicRoadmapDto prevTopic = roadmap.get(currentIndex - 1);
                Map<Long, Integer> attCount = progressRepository
                        .findByStudentIdAndExerciseTopicCourseId(studentId, course.getId()).stream()
                        .collect(Collectors.toMap(p -> p.getExercise().getId(), StudentExerciseProgress::getAttemptsCount));

                ExerciseSummaryDto pick = prevTopic.exercises().stream()
                        .max(Comparator.comparingInt(e -> attCount.getOrDefault(e.id(), 0)))
                        .orElse(prevTopic.exercises().get(0));

                return new RecommendationDto(
                        "REVIEW",
                        current.slug(),
                        prevTopic.slug(),
                        pick.id(),
                        pick.title(),
                        String.format("Tu precisión reciente en %s es %d%% (últimos %d intentos). Antes de seguir, repasa %s.",
                                current.shortTitle(), Math.round(recentAcc * 100), reviewWindowSize, prevTopic.shortTitle())
                );
            }
        }

        // 2. Subir dificultad si precisión reciente es alta
        int upWindowSize = Math.min(cfg.levelUpWindow(), topicAttempts.size());
        if (upWindowSize >= cfg.levelUpMinAttempts() && pending.size() > 1) {
            Double recentAcc = averageRecent(topicAttempts, cfg.levelUpWindow());
            if (recentAcc != null && recentAcc >= cfg.levelUpThreshold()) {
                ExerciseSummaryDto hardest = pending.stream()
                        .max(Comparator.comparingInt(ExerciseSummaryDto::difficulty))
                        .orElse(pending.get(0));
                return new RecommendationDto(
                        "UP",
                        current.slug(),
                        null,
                        hardest.id(),
                        hardest.title(),
                        String.format("Vas con %d%% en %s. Subimos la dificultad con un ejercicio más retador.",
                                Math.round(recentAcc * 100), current.shortTitle())
                );
            }
        }

        // 3. Siguiente ejercicio pendiente en orden
        ExerciseSummaryDto next = pending.get(0);
        return new RecommendationDto(
                "NEXT",
                current.slug(),
                null,
                next.id(),
                next.title(),
                String.format("Siguiente ejercicio de %s, en orden de dificultad.", current.shortTitle())
        );
    }

    public Double averageRecent(List<Attempt> attempts, int window) {
        if (attempts == null || attempts.isEmpty()) {
            return null;
        }
        int start = Math.max(0, attempts.size() - window);
        List<Attempt> slice = attempts.subList(start, attempts.size());
        double sum = 0;
        for (Attempt a : slice) {
            if (Boolean.TRUE.equals(a.getPassed())) sum += 1.0;
        }
        return sum / slice.size();
    }
}
