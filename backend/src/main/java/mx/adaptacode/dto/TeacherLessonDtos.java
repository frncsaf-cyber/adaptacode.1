package mx.adaptacode.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.adaptacode.entity.LessonQuestionType;

import java.util.List;

public final class TeacherLessonDtos {

    private TeacherLessonDtos() {}

    public record GenerateRequest(
            @NotBlank @Size(min = 100, max = 4000, message = "El material debe tener entre 100 y 4000 caracteres.") String material
    ) {}

    public record DraftQuestion(
            @NotNull LessonQuestionType type,
            String prompt,
            String codeSnippet,
            List<String> options,
            String answer,
            List<String> lines,
            String explanation
    ) {}

    public record GenerateResponse(List<DraftQuestion> questions) {}

    public record PublishRequest(
            @NotBlank @Size(max = 120) String title,
            @Size(max = 255) String description,
            @NotEmpty @Size(max = 10) List<DraftQuestion> questions,
            @Size(max = 255) String videoUrl
    ) {}

    public record TeacherLessonDto(Long id, String title, int questionCount, String videoUrl) {}

    public record VideoRequest(@Size(max = 255) String videoUrl) {}
}
