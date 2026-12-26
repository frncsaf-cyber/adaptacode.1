package mx.adaptacode.dto;

import jakarta.validation.constraints.NotBlank;
import mx.adaptacode.entity.TutorSender;
import mx.adaptacode.entity.TutorSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class TutorAndAnalyticsDtos {

    private TutorAndAnalyticsDtos() {}

    public record TutorMessageDto(
            Long id,
            TutorSender sender,
            TutorSource source,
            String message,
            Integer hintLevel,
            LocalDateTime createdAt
    ) {}

    public record HintResponse(
            int hintLevel,
            int maxHints,
            TutorSource source,
            String message
    ) {}

    public record ChatRequest(
            @NotBlank String message,
            String currentCode
    ) {}

    public record ChatResponse(
            TutorSender sender,
            TutorSource source,
            String message,
            int hintsUsed
    ) {}

    public record TopicMasteryDto(
            String slug,
            String shortTitle,
            Double mastery
    ) {}

    public record ErrorFrequencyDto(
            String category,
            long count
    ) {}

    public record DailyActivityDto(
            String date,
            long attempts
    ) {}

    public record AchievementDto(
            String code,
            String title,
            String description,
            boolean unlocked
    ) {}

    public record ReviewSuggestionDto(
            String kind,
            Long targetId,
            String title,
            String reason
    ) {}

    public record StudentProgressResponse(
            long totalAttempts,
            long solvedCount,
            int totalExercises,
            List<Double> rollingAccuracy,
            List<TopicMasteryDto> topicMastery,
            List<ErrorFrequencyDto> topErrors,
            List<DailyActivityDto> last7DaysActivity,
            int xpInLevel,
            int xpForNextLevel,
            int todayActions,
            int dailyGoalTarget,
            List<AchievementDto> achievements,
            ReviewSuggestionDto reviewSuggestion
    ) {}

    public record HardestTopicDto(
            String slug,
            String shortTitle,
            double averageMastery
    ) {}

    public record TeacherSummaryDto(
            int totalStudents,
            int activeStudents,
            Double groupAccuracy,
            int totalSolvedExercises,
            int atRiskCount,
            HardestTopicDto hardestTopic
    ) {}

    public record StudentStatusRowDto(
            Long studentId,
            String fullName,
            String email,
            String currentTopic,
            int solvedCount,
            int totalExercises,
            Double accuracy,
            Integer daysIdle,
            String status,
            String alertReason,
            Map<String, Double> topicMastery
    ) {}

    public record TeacherDashboardResponse(
            Long courseId,
            String courseTitle,
            String joinCode,
            TeacherSummaryDto summary,
            List<StudentStatusRowDto> students
    ) {}
}
