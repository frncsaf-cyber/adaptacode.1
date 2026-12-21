package mx.adaptacode.controller;

import mx.adaptacode.dto.TutorAndAnalyticsDtos.StudentProgressResponse;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.ExerciseService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students/me")
@PreAuthorize("hasRole('STUDENT')")
public class StudentProgressController {

    private final ExerciseService exerciseService;

    public StudentProgressController(ExerciseService exerciseService) {
        this.exerciseService = exerciseService;
    }

    @GetMapping("/progress")
    public ResponseEntity<StudentProgressResponse> getProgress(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam Long courseId
    ) {
        return ResponseEntity.ok(exerciseService.getStudentProgress(principal.id(), courseId));
    }
}
