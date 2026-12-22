package mx.adaptacode.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import mx.adaptacode.entity.CourseLevel;
import mx.adaptacode.entity.PlacementDifficulty;

import java.time.LocalDateTime;
import java.util.List;

public final class PlacementDtos {

    private PlacementDtos() {}

    public record PlacementStatusResponse(
            boolean enrolled,
            boolean completed,
            Integer score,
            Integer totalQuestions,
            CourseLevel level,
            String levelLabel,
            LocalDateTime completedAt
    ) {}

    public record PlacementQuestionDto(
            Long id,
            PlacementDifficulty difficulty,
            String prompt,
            String codeSnippet,
            List<String> options
    ) {}

    public record PlacementAnswerItem(
            @NotNull Long questionId,
            String selectedOption
    ) {}

    public record SubmitPlacementRequest(
            @NotEmpty List<PlacementAnswerItem> answers
    ) {}

    public record PlacementResultDto(
            int score,
            int totalQuestions,
            CourseLevel level,
            String levelLabel,
            LocalDateTime completedAt
    ) {}

    public record PendingStudentDto(
            Long studentId,
            String fullName,
            int score,
            int totalQuestions,
            CourseLevel level,
            String levelLabel,
            Long suggestedCourseId,
            String suggestedCourseTitle,
            LocalDateTime completedAt
    ) {}

    public record AssignStudentRequest(
            @NotNull Long studentId
    ) {}
}
