package mx.adaptacode.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class ExerciseDtos {

    private ExerciseDtos() {}

    public record ExerciseDetailDto(
            Long id,
            Long courseId,
            String topicSlug,
            String topicName,
            String slug,
            String title,
            int difficulty,
            String fnName,
            String prompt,
            String starterCode,
            String draftCode,
            String casesJson,
            int hintsUsed,
            boolean solved
    ) {}

    public record DraftRequest(
            @NotNull String code
    ) {}

    public record CaseResultDto(
            Object args,
            Object expected,
            Object actual,
            boolean passed,
            boolean actualUndefined,
            String errorName,
            String errorMessage
    ) {}

    public record FatalErrorDto(
            String name,
            String message
    ) {}

    public record SubmitAttemptRequest(
            @NotBlank String submittedCode,
            Integer executionMs,
            boolean timedOut,
            FatalErrorDto fatalError,
            List<String> logs,
            List<CaseResultDto> results
    ) {}

    public record SubmitAttemptResponse(
            Long attemptId,
            boolean passed,
            int passedCases,
            int totalCases,
            String errorCategory,
            boolean firstSolve,
            int xpAwarded,
            int totalXp,
            int level,
            String levelName,
            int currentStreak,
            String tutorDiagnosis,
            CourseDtos.RecommendationDto nextRecommendation
    ) {}
}
