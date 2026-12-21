package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.TutorService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exercises/{exerciseId}/tutor")
@PreAuthorize("hasRole('STUDENT')")
public class TutorController {

    private final TutorService tutorService;

    public TutorController(TutorService tutorService) {
        this.tutorService = tutorService;
    }

    @GetMapping("/messages")
    public ResponseEntity<List<TutorMessageDto>> getMessages(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId
    ) {
        return ResponseEntity.ok(tutorService.getMessages(principal.id(), exerciseId));
    }

    @PostMapping("/hint")
    public ResponseEntity<HintResponse> requestHint(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId
    ) {
        return ResponseEntity.ok(tutorService.requestHint(principal.id(), exerciseId));
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long exerciseId,
            @Valid @RequestBody ChatRequest request
    ) {
        return ResponseEntity.ok(tutorService.chat(principal.id(), exerciseId, request));
    }
}
