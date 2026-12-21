package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.CourseDtos.*;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.CourseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ResponseEntity<CourseSummaryDto> createCourse(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateCourseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(principal.id(), request));
    }

    @GetMapping
    public ResponseEntity<List<CourseSummaryDto>> listMyCourses(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(courseService.listMyCourses(principal));
    }

    @PostMapping("/join")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<CourseSummaryDto> joinCourse(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody JoinCourseRequest request
    ) {
        return ResponseEntity.ok(courseService.joinCourse(principal.id(), request));
    }

    @GetMapping("/{courseId}/roadmap")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<RoadmapResponse> getRoadmap(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long courseId
    ) {
        return ResponseEntity.ok(courseService.getRoadmap(principal.id(), courseId));
    }
}
