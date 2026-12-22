package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.PlacementDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.PlacementService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/placement")
@PreAuthorize("hasRole('STUDENT')")
public class PlacementController {

    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @GetMapping("/status")
    public ResponseEntity<PlacementStatusResponse> status(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(placementService.getStatus(principal.id()));
    }

    @GetMapping("/questions")
    public ResponseEntity<List<PlacementQuestionDto>> questions(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(placementService.getQuestions(principal.id()));
    }

    @PostMapping("/submit")
    public ResponseEntity<PlacementResultDto> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubmitPlacementRequest request
    ) {
        return ResponseEntity.ok(placementService.submit(principal.id(), request));
    }
}
