package mx.adaptacode.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.adaptacode.entity.CourseLevel;

import java.util.List;

public final class CourseDtos {

    private CourseDtos() {}

    public record AdaptiveConfig(
            int reviewWindow,
            int reviewMinAttempts,
            double reviewThreshold,
            int levelUpWindow,
            int levelUpMinAttempts,
            double levelUpThreshold
    ) {
        public static AdaptiveConfig defaults() {
            return new AdaptiveConfig(5, 4, 0.50, 5, 3, 0.85);
        }
    }

    public record CreateCourseRequest(
            @NotBlank @Size(max = 150) String title,
            String description,
            CourseLevel level,
            AdaptiveConfig adaptiveConfig
    ) {}

    public record UpdateCourseLevelRequest(
            @NotNull CourseLevel level
    ) {}

    public record JoinCourseRequest(
            @NotBlank @Size(max = 16) String joinCode
    ) {}

    public record CourseSummaryDto(
            Long id,
            String slug,
            String title,
            String description,
            String language,
            CourseLevel level,
            String levelLabel,
            String joinCode,
            String teacherName
    ) {}

    public record RecommendationDto(
            String kind,
            String topicSlug,
            String reviewTopicSlug,
            Long exerciseId,
            String exerciseTitle,
            String reason
    ) {}

    public record ExerciseSummaryDto(
            Long id,
            String slug,
            String title,
            int difficulty,
            boolean solved
    ) {}

    public record TopicRoadmapDto(
            Long id,
            String slug,
            String title,
            String shortTitle,
            boolean unlocked,
            boolean done,
            Double mastery,
            int solvedCount,
            int totalCount,
            List<ExerciseSummaryDto> exercises
    ) {}

    public record RoadmapResponse(
            Long courseId,
            String courseTitle,
            RecommendationDto recommendation,
            List<TopicRoadmapDto> topics
    ) {}
}
