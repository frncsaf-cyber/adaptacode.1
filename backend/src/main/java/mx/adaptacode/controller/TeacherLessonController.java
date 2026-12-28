package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.TeacherLessonDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.TeacherLessonService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teacher/courses/{courseId}/lessons")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
public class TeacherLessonController {

    private final TeacherLessonService service;

    public TeacherLessonController(TeacherLessonService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeacherLessonDto> list(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long courseId) {
        return service.list(principal.id(), courseId);
    }

    @PostMapping("/generate")
    public GenerateResponse generate(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long courseId,
                                     @Valid @RequestBody GenerateRequest request) {
        return service.generate(principal.id(), courseId, request.material());
    }

    @PostMapping
    public ResponseEntity<TeacherLessonDto> publish(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long courseId,
                                                    @Valid @RequestBody PublishRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.publish(principal.id(), courseId, request));
    }

    @PutMapping("/{lessonId}/video")
    public ResponseEntity<Void> setVideo(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long courseId,
                                         @PathVariable Long lessonId, @Valid @RequestBody VideoRequest request) {
        service.setVideo(principal.id(), courseId, lessonId, request.videoUrl());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{lessonId}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long courseId,
                                       @PathVariable Long lessonId) {
        service.remove(principal.id(), courseId, lessonId);
        return ResponseEntity.noContent().build();
    }
}
