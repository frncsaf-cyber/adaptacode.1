package mx.adaptacode.dto;

import jakarta.validation.constraints.NotNull;
import mx.adaptacode.entity.LessonAttemptStatus;
import mx.adaptacode.entity.LessonQuestionType;

import java.time.LocalDateTime;
import java.util.List;

public final class LessonDtos {

    private LessonDtos() {}

    public record LessonSummaryDto(
            Long id,
            String slug,
            String title,
            String description,
            int orderIndex,
            int xpReward,
            int questionCount,
            boolean unlocked,
            boolean completed,
            int xpEarned,
            LocalDateTime completedAt,
            Long courseId
    ) {}

    public record LessonQuestionDto(
            Long id,
            LessonQuestionType type,
            String prompt,
            String codeSnippet,
            List<String> options,
            int orderIndex
    ) {}

    public record StartLessonResponse(
            Long attemptId,
            Long lessonId,
            String lessonSlug,
            String lessonTitle,
            int xpReward,
            boolean alreadyCompleted,
            int livesRemaining,
            int maxLives,
            int currentIndex,
            List<LessonQuestionDto> questions,
            String videoUrl
    ) {}

    public record LessonAnswerRequest(
            @NotNull Long questionId,
            String answerText,
            List<String> answerLines
    ) {}

    public record LessonAnswerResponse(
            boolean correct,
            String explanation,
            String correctAnswerDisplay,
            int livesRemaining,
            int currentIndex,
            int correctCount,
            int totalQuestions,
            LessonAttemptStatus attemptStatus,
            int xpAwarded,
            boolean alreadyCompleted,
            int totalXp,
            int level,
            String levelName,
            int currentStreak
    ) {}
}
