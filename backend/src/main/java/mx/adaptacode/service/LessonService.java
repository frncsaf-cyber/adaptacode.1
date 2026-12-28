package mx.adaptacode.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.dto.LessonDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LessonService {

    public static final int MAX_LIVES = 3;
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final LessonRepository lessonRepository;
    private final LessonQuestionRepository questionRepository;
    private final LessonAttemptRepository attemptRepository;
    private final LessonCompletionRepository completionRepository;
    private final UserRepository userRepository;
    private final AdaptiveEngineService adaptiveEngineService;
    private final ObjectMapper objectMapper;
    private final EnrollmentRepository enrollmentRepository;

    public LessonService(
            LessonRepository lessonRepository,
            LessonQuestionRepository questionRepository,
            LessonAttemptRepository attemptRepository,
            LessonCompletionRepository completionRepository,
            UserRepository userRepository,
            AdaptiveEngineService adaptiveEngineService,
            ObjectMapper objectMapper,
            EnrollmentRepository enrollmentRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.completionRepository = completionRepository;
        this.userRepository = userRepository;
        this.adaptiveEngineService = adaptiveEngineService;
        this.objectMapper = objectMapper;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<LessonSummaryDto> listLessons(Long studentId) {
        List<Lesson> lessons = new ArrayList<>(lessonRepository.findByCourseIdIsNullAndIsActiveTrueOrderByOrderIndexAsc());
        List<Long> courseIds = enrollmentRepository.findByStudentIdAndStatus(studentId, EnrollmentStatus.ACTIVE).stream()
                .map(e -> e.getCourse().getId())
                .toList();
        if (!courseIds.isEmpty()) {
            lessons.addAll(lessonRepository.findByCourseIdInAndIsActiveTrueOrderByOrderIndexAsc(courseIds));
        }
        Map<Long, LessonCompletion> completionsByLesson = completionRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(c -> c.getLesson().getId(), c -> c, (a, b) -> a));

        List<LessonSummaryDto> result = new ArrayList<>();
        boolean prevCompleted = true;
        for (Lesson lesson : lessons) {
            LessonCompletion completion = completionsByLesson.get(lesson.getId());
            boolean completed = completion != null;
            // Las del docente no dependen de la secuencia base.
            boolean custom = lesson.getCourseId() != null;
            boolean unlocked = custom || prevCompleted;
            int questionCount = questionRepository.findByLessonIdOrderByOrderIndexAsc(lesson.getId()).size();
            result.add(new LessonSummaryDto(
                    lesson.getId(),
                    lesson.getSlug(),
                    lesson.getTitle(),
                    lesson.getDescription(),
                    lesson.getOrderIndex(),
                    lesson.getXpReward(),
                    questionCount,
                    unlocked,
                    completed,
                    completed ? completion.getXpAwarded() : 0,
                    completed ? completion.getCompletedAt() : null,
                    lesson.getCourseId()
            ));
            if (!custom) prevCompleted = completed;
        }
        return result;
    }

    @Transactional
    public StartLessonResponse startLesson(Long studentId, Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .filter(l -> Boolean.TRUE.equals(l.getIsActive()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LESSON_NOT_FOUND", "Lección no encontrada."));

        ensureUnlocked(studentId, lesson);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        // Cerrar intentos previos abiertos de la misma lección para iniciar limpio con 3 vidas.
        List<LessonAttempt> open = attemptRepository
                .findByStudentIdAndLessonIdAndStatus(studentId, lessonId, LessonAttemptStatus.IN_PROGRESS);
        LocalDateTime now = LocalDateTime.now();
        for (LessonAttempt old : open) {
            old.setStatus(LessonAttemptStatus.FAILED);
            old.setFinishedAt(now);
            attemptRepository.save(old);
        }

        List<LessonQuestion> questions = questionRepository.findByLessonIdOrderByOrderIndexAsc(lessonId);
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "NO_QUESTIONS", "Esta lección aún no tiene preguntas.");
        }

        LessonAttempt attempt = new LessonAttempt();
        attempt.setStudent(student);
        attempt.setLesson(lesson);
        attempt.setLivesRemaining(MAX_LIVES);
        attempt.setCurrentIndex(0);
        attempt.setCorrectCount(0);
        attempt.setStatus(LessonAttemptStatus.IN_PROGRESS);
        attempt.setXpAwarded(0);
        attempt = attemptRepository.save(attempt);

        boolean alreadyCompleted = completionRepository.existsByStudentIdAndLessonId(studentId, lessonId);
        List<LessonQuestionDto> qDtos = questions.stream()
                .map(this::toPublicQuestion)
                .toList();

        return new StartLessonResponse(
                attempt.getId(),
                lesson.getId(),
                lesson.getSlug(),
                lesson.getTitle(),
                lesson.getXpReward(),
                alreadyCompleted,
                attempt.getLivesRemaining(),
                MAX_LIVES,
                attempt.getCurrentIndex(),
                qDtos,
                lesson.getVideoUrl()
        );
    }

    @Transactional
    public LessonAnswerResponse submitAnswer(Long studentId, Long lessonId, Long attemptId, LessonAnswerRequest req) {
        LessonAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ATTEMPT_NOT_FOUND", "Intento no encontrado."));

        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "No tienes permiso para responder este intento.");
        }
        if (!attempt.getLesson().getId().equals(lessonId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "LESSON_MISMATCH", "El intento no corresponde a esta lección.");
        }
        if (attempt.getStatus() != LessonAttemptStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "ATTEMPT_FINISHED", "Este intento ya terminó.");
        }

        List<LessonQuestion> questions = questionRepository.findByLessonIdOrderByOrderIndexAsc(lessonId);
        int idx = attempt.getCurrentIndex();
        if (idx >= questions.size()) {
            throw new ApiException(HttpStatus.CONFLICT, "ATTEMPT_FINISHED", "Ya no hay más preguntas en este intento.");
        }

        LessonQuestion current = questions.get(idx);
        if (!current.getId().equals(req.questionId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "WRONG_QUESTION_ORDER", "Debes responder la pregunta actual.");
        }

        JsonNode answerNode = parseJsonNode(current.getCorrectAnswerJson());
        boolean correct = gradeQuestion(current.getQuestionType(), answerNode, req);
        String displayAnswer = answerNode.has("display") ? answerNode.get("display").asText("") : "";

        if (correct) {
            attempt.setCorrectCount(attempt.getCorrectCount() + 1);
        } else {
            attempt.setLivesRemaining(Math.max(0, attempt.getLivesRemaining() - 1));
        }

        int nextIndex = idx + 1;
        attempt.setCurrentIndex(nextIndex);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Estudiante no encontrado."));

        boolean alreadyCompleted = completionRepository.existsByStudentIdAndLessonId(studentId, lessonId);
        int xpAwarded = 0;

        if (attempt.getLivesRemaining() == 0) {
            attempt.setStatus(LessonAttemptStatus.FAILED);
            attempt.setFinishedAt(LocalDateTime.now());
        } else if (nextIndex >= questions.size()) {
            attempt.setStatus(LessonAttemptStatus.COMPLETED);
            attempt.setFinishedAt(LocalDateTime.now());
            if (!alreadyCompleted) {
                xpAwarded = attempt.getLesson().getXpReward();
                attempt.setXpAwarded(xpAwarded);

                LessonCompletion completion = new LessonCompletion();
                completion.setStudent(student);
                completion.setLesson(attempt.getLesson());
                completion.setXpAwarded(xpAwarded);
                completionRepository.save(completion);

                student.setXp(student.getXp() + xpAwarded);
                adaptiveEngineService.updateStreak(student);
                userRepository.save(student);
            }
        }

        attemptRepository.save(attempt);
        int level = adaptiveEngineService.levelOf(student.getXp());

        return new LessonAnswerResponse(
                correct,
                current.getExplanation(),
                displayAnswer,
                attempt.getLivesRemaining(),
                attempt.getCurrentIndex(),
                attempt.getCorrectCount(),
                questions.size(),
                attempt.getStatus(),
                xpAwarded,
                alreadyCompleted,
                student.getXp(),
                level,
                adaptiveEngineService.levelName(level),
                student.getCurrentStreak()
        );
    }

    private void ensureUnlocked(Long studentId, Lesson target) {
        if (target.getCourseId() != null) {
            if (!enrollmentRepository.existsByCourseIdAndStudentIdAndStatus(
                    target.getCourseId(), studentId, EnrollmentStatus.ACTIVE)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Esta lección es de otro curso.");
            }
            return;
        }
        List<Lesson> all = lessonRepository.findByCourseIdIsNullAndIsActiveTrueOrderByOrderIndexAsc();
        Set<Long> completedIds = completionRepository.findByStudentId(studentId).stream()
                .map(c -> c.getLesson().getId())
                .collect(Collectors.toSet());

        boolean prevCompleted = true;
        for (Lesson l : all) {
            if (l.getId().equals(target.getId())) {
                if (!prevCompleted) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "LESSON_LOCKED",
                            "Debes completar la lección anterior para desbloquear esta lección.");
                }
                return;
            }
            prevCompleted = completedIds.contains(l.getId());
        }
    }

    private LessonQuestionDto toPublicQuestion(LessonQuestion q) {
        List<String> options = new ArrayList<>(parseStringList(q.getOptionsJson()));
        if (q.getQuestionType() == LessonQuestionType.ORDER_LINES) {
            List<String> correctLines = readStringArray(parseJsonNode(q.getCorrectAnswerJson()), "lines");
            options = shuffleNotMatchingOrder(options, correctLines);
        } else {
            Collections.shuffle(options);
        }
        return new LessonQuestionDto(
                q.getId(),
                q.getQuestionType(),
                q.getPrompt(),
                q.getCodeSnippet(),
                options,
                q.getOrderIndex()
        );
    }

    static List<String> shuffleNotMatchingOrder(List<String> source, List<String> correctOrder) {
        List<String> copy = new ArrayList<>(source);
        if (copy.size() <= 1) {
            return copy;
        }
        for (int i = 0; i < 12; i++) {
            Collections.shuffle(copy);
            if (!sameLines(copy, correctOrder)) {
                return copy;
            }
        }
        // Respaldo determinista si el azar coincidió todas las veces.
        if (sameLines(copy, correctOrder)) {
            Collections.reverse(copy);
        }
        if (sameLines(copy, correctOrder) && copy.size() >= 2) {
            Collections.swap(copy, 0, 1);
        }
        return copy;
    }

    static boolean gradeQuestion(LessonQuestionType type, JsonNode answerNode, LessonAnswerRequest req) {
        return switch (type) {
            case MULTIPLE_CHOICE -> {
                String submitted = req.answerText() == null ? "" : req.answerText().trim();
                if (submitted.isEmpty()) yield false;
                List<String> accepted = readStringArray(answerNode, "accepted");
                yield accepted.stream().anyMatch(a -> submitted.equals(a.trim()));
            }
            case FILL_BLANK -> {
                String submitted = normalizeFillBlank(req.answerText());
                if (submitted.isEmpty()) yield false;
                List<String> accepted = readStringArray(answerNode, "accepted");
                yield accepted.stream().anyMatch(a -> submitted.equals(normalizeFillBlank(a)));
            }
            case ORDER_LINES -> {
                List<String> expected = readStringArray(answerNode, "lines");
                List<String> submitted = req.answerLines();
                yield submitted != null && sameLines(submitted, expected);
            }
        };
    }

    static String normalizeFillBlank(String raw) {
        if (raw == null) {
            return "";
        }
        String normalized = raw.replace('\'', '"').trim();
        while (normalized.endsWith(";")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }
        return normalized.replaceAll("\\s+", "");
    }

    private static boolean sameLines(List<String> a, List<String> b) {
        if (a == null || b == null || a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            String left = a.get(i) == null ? "" : a.get(i).trim();
            String right = b.get(i) == null ? "" : b.get(i).trim();
            if (!left.equals(right)) {
                return false;
            }
        }
        return true;
    }

    private List<String> parseStringList(String json) {
        try {
            return objectMapper.readValue(json, STRING_LIST);
        } catch (Exception e) {
            return List.of();
        }
    }

    private JsonNode parseJsonNode(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INVALID_QUESTION_DATA",
                    "Datos de pregunta inválidos.");
        }
    }

    private static List<String> readStringArray(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (JsonNode item : node) {
            out.add(item.asText());
        }
        return out;
    }
}
