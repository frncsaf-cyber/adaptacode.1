package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.LessonDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.LessonService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lessons")
@PreAuthorize("hasRole('STUDENT')")
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    public ResponseEntity<List<LessonSummaryDto>> list(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(lessonService.listLessons(principal.id()));
    }

    @PostMapping("/{lessonId}/start")
    public ResponseEntity<StartLessonResponse> start(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long lessonId
    ) {
        return ResponseEntity.ok(lessonService.startLesson(principal.id(), lessonId));
    }

    @PostMapping("/{lessonId}/attempts/{attemptId}/answer")
    public ResponseEntity<LessonAnswerResponse> answer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long lessonId,
            @PathVariable Long attemptId,
            @Valid @RequestBody LessonAnswerRequest request
    ) {
        return ResponseEntity.ok(lessonService.submitAnswer(principal.id(), lessonId, attemptId, request));
    }
}
