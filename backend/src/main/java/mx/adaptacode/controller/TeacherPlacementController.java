package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.PlacementDtos.AssignStudentRequest;
import mx.adaptacode.dto.PlacementDtos.PendingStudentDto;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.PlacementService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teacher")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
public class TeacherPlacementController {

    private final PlacementService placementService;

    public TeacherPlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping("/pending-students")
    public ResponseEntity<List<PendingStudentDto>> pendingStudents(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(placementService.listPendingStudents(principal.id()));
    }

    @PostMapping("/courses/{courseId}/assign-student")
    public ResponseEntity<Void> assignStudent(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long courseId,
            @Valid @RequestBody AssignStudentRequest request
    ) {
        placementService.assignStudentToCourse(principal.id(), courseId, request.studentId());
        return ResponseEntity.ok().build();
    }
}
