package mx.adaptacode.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.adaptacode.config.AppProperties;
import mx.adaptacode.dto.CourseDtos.TopicRoadmapDto;
import mx.adaptacode.dto.ExerciseDtos.CaseResultDto;
import mx.adaptacode.dto.ExerciseDtos.SubmitAttemptRequest;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.*;
import mx.adaptacode.entity.*;
import mx.adaptacode.exception.ApiException;
import mx.adaptacode.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TutorService {

    private static final Pattern HINT_INTENT = Pattern.compile("pista|ayuda|help|no entiendo|atorad|trabad", Pattern.CASE_INSENSITIVE);
    private static final Pattern SOLUTION_INTENT = Pattern.compile("soluci|respuesta|d[aá]mela|c[oó]digo completo", Pattern.CASE_INSENSITIVE);
    private static final Pattern ERROR_INTENT = Pattern.compile("error|compila|falla|no funciona|mal|por qu[eé]", Pattern.CASE_INSENSITIVE);
    private static final Pattern REF_ERROR = Pattern.compile("(\\w+) is not defined");

    private final TutorMessageRepository messageRepository;
    private final StudentExerciseProgressRepository progressRepository;
    private final AttemptRepository attemptRepository;
    private final ExerciseRepository exerciseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final AdaptiveEngineService adaptiveEngineService;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ConcurrentHashMap<Long, Deque<Long>> llmCallsByUser = new ConcurrentHashMap<>();

    public TutorService(
            TutorMessageRepository messageRepository,
            StudentExerciseProgressRepository progressRepository,
            AttemptRepository attemptRepository,
            ExerciseRepository exerciseRepository,
            EnrollmentRepository enrollmentRepository,
            UserRepository userRepository,
            AdaptiveEngineService adaptiveEngineService,
            AppProperties properties,
            ObjectMapper objectMapper
    ) {
        this.messageRepository = messageRepository;
        this.progressRepository = progressRepository;
        this.attemptRepository = attemptRepository;
        this.exerciseRepository = exerciseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.adaptiveEngineService = adaptiveEngineService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String classifyError(SubmitAttemptRequest req) {
        if (req.timedOut()) return "bucle";
        if (req.fatalError() != null) {
            return switch (req.fatalError().name()) {
                case "SyntaxError" -> "sintaxis";
                case "NoFn" -> "nombre de función";
                default -> "carga";
            };
        }
        if (req.results() == null) return "resultado incorrecto";
        return req.results().stream()
                .filter(c -> !c.passed())
                .findFirst()
                .map(bad -> {
                    if (bad.errorName() != null) {
                        return "ReferenceError".equals(bad.errorName()) ? "variable no definida" : "excepción";
                    }
                    if (bad.actualUndefined()) return "falta return";
                    return "resultado incorrecto";
                })
                .orElse("");
    }

    public String diagnoseAttempt(Exercise ex, SubmitAttemptRequest req) {
        if (req.timedOut()) {
            return "Tu código tardó más de 2 segundos. Casi seguro hay un <b>ciclo infinito</b>: revisa que algo dentro del ciclo cambie la condición.";
        }
        if (req.fatalError() != null) {
            String name = req.fatalError().name();
            String msg = req.fatalError().message();
            if ("NoFn".equals(name)) {
                return "No encuentro la función <code>" + esc(ex.getFnName()) + "</code>. El nombre debe ser exactamente ese.";
            }
            if ("SyntaxError".equals(name)) {
                return "Hay un error de sintaxis (<code>" + esc(msg) + "</code>). Revisa llaves, paréntesis y comillas que no cierran.";
            }
            return "Tu código falló al cargar: <code>" + esc(name + ": " + msg) + "</code>.";
        }

        List<CaseResultDto> results = req.results() != null ? req.results() : List.of();
        CaseResultDto bad = results.stream().filter(c -> !c.passed()).findFirst().orElse(null);
        if (bad == null) {
            return "Tu código pasó todas las pruebas.";
        }

        String call = ex.getFnName() + "(" + formatArgs(bad.args()) + ")";
        if (bad.errorName() != null) {
            Matcher m = bad.errorMessage() != null ? REF_ERROR.matcher(bad.errorMessage()) : null;
            if (m != null && m.find()) {
                return "En <code>" + esc(call) + "</code> aparece <code>" + esc(m.group(1))
                        + "</code>, pero no está definida. ¿La declaraste con let/const o la escribiste distinto en otra línea?";
            }
            return "En <code>" + esc(call) + "</code> hubo un error: <code>"
                    + esc(bad.errorName() + ": " + bad.errorMessage()) + "</code>.";
        }
        if (bad.actualUndefined()) {
            return "<code>" + esc(call) + "</code> regresó <code>undefined</code>. ¿Falta un <b>return</b>?";
        }
        long passedCount = results.stream().filter(CaseResultDto::passed).count();
        return String.format("Pasaste %d de %d pruebas. Con <code>%s</code> esperaba <code>%s</code> y obtuve <code>%s</code>.",
                passedCount, results.size(), esc(call), esc(toJson(bad.expected())), esc(toJson(bad.actual())));
    }

    @Transactional
    public void recordAttemptFeedback(User student, Exercise exercise, String diagnosis) {
        saveMessage(student, exercise, TutorSender.TUTOR, TutorSource.RULES, diagnosis, null);
    }

    @Transactional(readOnly = true)
    public List<TutorMessageDto> getMessages(Long studentId, Long exerciseId) {
        verifyExerciseAccess(studentId, exerciseId);
        return messageRepository.findByStudentIdAndExerciseIdOrderByCreatedAtAsc(studentId, exerciseId).stream()
                .map(m -> new TutorMessageDto(m.getId(), m.getSender(), m.getSource(), m.getMessage(), m.getHintLevel(), m.getCreatedAt()))
                .toList();
    }

    @Transactional
    public HintResponse requestHint(Long studentId, Long exerciseId) {
        Exercise ex = verifyExerciseAccess(studentId, exerciseId);
        User student = userRepository.getReferenceById(studentId);
        List<String> hints = parseHints(ex);

        StudentExerciseProgress prog = progressRepository.findByStudentIdAndExerciseId(studentId, exerciseId)
                .orElseGet(() -> {
                    StudentExerciseProgress p = new StudentExerciseProgress();
                    p.setStudent(student);
                    p.setExercise(ex);
                    return p;
                });

        if (prog.getHintsUsed() >= hints.size()) {
            String msg = "Ya usaste las " + hints.size() + " pistas. Si sigues atorado, pregúntame qué error tienes.";
            saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, msg, prog.getHintsUsed());
            return new HintResponse(prog.getHintsUsed(), hints.size(), TutorSource.RULES, msg);
        }

        int nextLevel = prog.getHintsUsed() + 1;
        prog.setHintsUsed(nextLevel);
        progressRepository.save(prog);

        String rawHint = hints.get(nextLevel - 1);
        String msg = nextLevel == hints.size()
                ? "<b>Pista " + nextLevel + " de " + hints.size() + ".</b> <code>" + esc(rawHint) + "</code>"
                : "<b>Pista " + nextLevel + " de " + hints.size() + ".</b> " + esc(rawHint);

        saveMessage(student, ex, TutorSender.TUTOR, TutorSource.HINT, msg, nextLevel);
        return new HintResponse(nextLevel, hints.size(), TutorSource.HINT, msg);
    }

    @Transactional
    public ChatResponse chat(Long studentId, Long exerciseId, ChatRequest req) {
        Exercise ex = verifyExerciseAccess(studentId, exerciseId);
        User student = userRepository.getReferenceById(studentId);
        String userText = req.message().trim();
        saveMessage(student, ex, TutorSender.USER, TutorSource.USER_INPUT, esc(userText), null);

        StudentExerciseProgress prog = progressRepository.findByStudentIdAndExerciseId(studentId, exerciseId).orElse(null);
        int hintsUsed = prog != null ? prog.getHintsUsed() : 0;

        if (HINT_INTENT.matcher(userText).find()) {
            HintResponse hint = requestHint(studentId, exerciseId);
            return new ChatResponse(TutorSender.TUTOR, hint.source(), hint.message(), hint.hintLevel());
        }

        if (SOLUTION_INTENT.matcher(userText).find()) {
            String reply = "No te doy la respuesta completa para que practiques. Si quieres, te doy una pista (llevas " + hintsUsed + " de 3).";
            saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, reply, null);
            return new ChatResponse(TutorSender.TUTOR, TutorSource.RULES, reply, hintsUsed);
        }

        List<Attempt> attempts = attemptRepository.findByStudentIdAndCourseIdOrderByCreatedAtAsc(
                studentId, ex.getTopic().getCourse().getId());
        Attempt lastForExercise = attempts.stream()
                .filter(a -> a.getExercise().getId().equals(exerciseId))
                .reduce((first, second) -> second)
                .orElse(null);

        if (ERROR_INTENT.matcher(userText).find()) {
            if (lastForExercise == null) {
                String reply = "Todavía no has ejecutado tu código. Pulsa <b>Ejecutar</b> y reviso qué pasó.";
                saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, reply, null);
                return new ChatResponse(TutorSender.TUTOR, TutorSource.RULES, reply, hintsUsed);
            }
            if (Boolean.TRUE.equals(lastForExercise.getPassed())) {
                String reply = "Tu última ejecución pasó todas las pruebas.";
                saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, reply, null);
                return new ChatResponse(TutorSender.TUTOR, TutorSource.RULES, reply, hintsUsed);
            }
        }

        // Capa 2: LLM si está habilitado; si no, respuesta por reglas
        if (isLlmEnabled() && !allowLlmCall(studentId)) {
            String limitMsg = "Llegaste al límite de ayuda con IA por ahora (para no gastar la cuota). Intenta en unos segundos o usa una pista o revisa tu último error.";
            saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, limitMsg, null);
            return new ChatResponse(TutorSender.TUTOR, TutorSource.RULES, limitMsg, hintsUsed);
        }
        String llmReply = tryLlmReply(ex, req.currentCode(), userText, lastForExercise, studentId);
        if (llmReply != null) {
            saveMessage(student, ex, TutorSender.TUTOR, TutorSource.LLM, llmReply, null);
            return new ChatResponse(TutorSender.TUTOR, TutorSource.LLM, llmReply, hintsUsed);
        }

        String fallback = "Puedo explicarte el error de tu última ejecución (escribe <i>\"qué error tengo\"</i>) o darte una <b>pista</b>. ¿Cuál prefieres?";
        saveMessage(student, ex, TutorSender.TUTOR, TutorSource.RULES, fallback, null);
        return new ChatResponse(TutorSender.TUTOR, TutorSource.RULES, fallback, hintsUsed);
    }
    private String tryLlmReply(Exercise ex, String currentCode, String userQuestion, Attempt lastAttempt, Long studentId) {
        var llm = properties.tutor() != null ? properties.tutor().llm() : null;
        if (llm == null || !llm.enabled() || llm.apiKey() == null || llm.apiKey().isBlank()) {
            return null;
        }
        if (userQuestion != null && userQuestion.length() > 600) {
            userQuestion = userQuestion.substring(0, 600);
        }
        try {
            String systemPrompt = "Eres un tutor socrático de programación en JavaScript para AdaptaCode. "
                    + "Reglas estrictas: NUNCA entregues la solución completa, NUNCA escribas la función terminada y NUNCA hagas el trabajo por el estudiante. "
                    + "Tu rol es orientar: explica el concepto, señala el error o da una pista pequeña. "
                    + "Responde en español en máximo 3 frases claras y termina con una pregunta guía para que el estudiante piense.";
            String attemptContext = buildAttemptContext(lastAttempt);
            String userContext = "Ejercicio: " + ex.getTitle() + "\nEnunciado: " + ex.getPrompt()
                    + "\nCódigo actual del estudiante:\n" + (currentCode != null ? currentCode : "(vacío)")
                    + "\nÚltimo resultado de ejecución:\n" + attemptContext
                    + "\nPregunta del estudiante: " + userQuestion;

            Map<String, Object> body = Map.of(
                    "model", llm.model(),
                    "temperature", 0.4,
                    "max_tokens", 1024,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userContext)
                    )
            );
            String payload = objectMapper.writeValueAsString(body);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(llm.apiUrl()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + llm.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                JsonNode root = objectMapper.readTree(response.body());
                JsonNode content = root.path("choices").path(0).path("message").path("content");
                if (!content.isMissingNode() && !content.asText().isBlank()) {
                    return esc(content.asText().trim());
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private String buildAttemptContext(Attempt lastAttempt) {
        if (lastAttempt == null) return "Sin ejecuciones todavía.";
        StringBuilder sb = new StringBuilder();
        sb.append("Aprobado: ").append(Boolean.TRUE.equals(lastAttempt.getPassed()) ? "sí" : "no");
        if (lastAttempt.getPassedCases() != null && lastAttempt.getTotalCases() != null) {
            sb.append(" (").append(lastAttempt.getPassedCases()).append("/").append(lastAttempt.getTotalCases()).append(" casos)");
        }
        if (lastAttempt.getErrorCategory() != null && !lastAttempt.getErrorCategory().isBlank()) {
            sb.append("\nTipo de error: ").append(lastAttempt.getErrorCategory());
        }
        String results = lastAttempt.getTestResultsJson();
        if (results != null && !results.isBlank()) {
            String trimmed = results.length() > 700 ? results.substring(0, 700) + "..." : results;
            sb.append("\nDetalle de pruebas (resumen): ").append(trimmed);
        }
        return sb.toString();
    }

    private boolean isLlmEnabled() {
        var llm = properties.tutor() != null ? properties.tutor().llm() : null;
        return llm != null && llm.enabled() && llm.apiKey() != null && !llm.apiKey().isBlank();
    }

    private boolean allowLlmCall(Long studentId) {
        long now = System.currentTimeMillis();
        long dayMs = 24L * 60 * 60 * 1000;
        Deque<Long> q = llmCallsByUser.computeIfAbsent(studentId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > dayMs) q.pollFirst();
            if (!q.isEmpty() && now - q.peekLast() < 10_000) return false; // enfriamiento 10s
            if (q.size() >= 20) return false; // máximo 20 por día por alumno
            q.addLast(now);
            return true;
        }
    }

    private Exercise verifyExerciseAccess(Long studentId, Long exerciseId) {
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
            throw new ApiException(HttpStatus.FORBIDDEN, "TOPIC_LOCKED", "Este tema aún está bloqueado.");
        }
        return ex;
    }

    private List<String> parseHints(Exercise ex) {
        try {
            return objectMapper.readValue(ex.getHintsJson(), new TypeReference<>() {});
        } catch (Exception e) {
            return List.of("Revisa el enunciado paso a paso.");
        }
    }

    private void saveMessage(User student, Exercise exercise, TutorSender sender, TutorSource source, String message, Integer hintLevel) {
        TutorMessage m = new TutorMessage();
        m.setStudent(student);
        m.setExercise(exercise);
        m.setSender(sender);
        m.setSource(source);
        m.setMessage(message);
        m.setHintLevel(hintLevel);
        messageRepository.save(m);
    }

    private String formatArgs(Object args) {
        if (args instanceof List<?> list) {
            return list.stream().map(this::toJson).collect(java.util.stream.Collectors.joining(", "));
        }
        return toJson(args);
    }

    private String toJson(Object value) {
        if (value == null) return "null";
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    private String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
