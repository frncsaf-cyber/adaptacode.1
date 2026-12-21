package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.ExerciseDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.ExerciseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exercises")
@PreAuthorize("hasRole('STUDENT')")
public class ExerciseController {

    private final ExerciseService exerciseService;

    public ExerciseController(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
    }

    @GetMapping("/{exerciseId}")
    public ResponseEntity<ExerciseDetailDto> getExercise(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId
    ) {
        return ResponseEntity.ok(exerciseService.getExercise(principal.id(), exerciseId));
    }

    @PutMapping("/{exerciseId}/draft")
    public ResponseEntity<Void> saveDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId,
            @Valid @RequestBody DraftRequest request
    ) {
        exerciseService.saveDraft(principal.id(), exerciseId, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{exerciseId}/attempts")
    public ResponseEntity<SubmitAttemptResponse> submitAttempt(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId,
            @Valid @RequestBody SubmitAttemptRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(exerciseService.submitAttempt(principal.id(), exerciseId, request));
    }
}
