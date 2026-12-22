package mx.adaptacode.controller;

import jakarta.validation.Valid;
import mx.adaptacode.dto.CourseDtos.CourseSummaryDto;
import mx.adaptacode.dto.CourseDtos.UpdateCourseLevelRequest;
import mx.adaptacode.dto.TutorAndAnalyticsDtos.TeacherDashboardResponse;
import mx.adaptacode.security.UserPrincipal;
import mx.adaptacode.service.CourseService;
import mx.adaptacode.service.TeacherDashboardService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/teacher/courses/{courseId}")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
public class TeacherController {

    private final TeacherDashboardService dashboardService;
    private final CourseService courseService;

    public TeacherController(TeacherDashboardService dashboardService, CourseService courseService) {
        this.dashboardService = dashboardService;
        this.courseService = courseService;
    }

    @PatchMapping("/level")
    public ResponseEntity<CourseSummaryDto> updateLevel(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long courseId,
            @Valid @RequestBody UpdateCourseLevelRequest request
    ) {
        return ResponseEntity.ok(courseService.updateCourseLevel(principal.id(), courseId, request.level()));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<TeacherDashboardResponse> getDashboard(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long courseId
    ) {
        return ResponseEntity.ok(dashboardService.getDashboard(principal.id(), courseId));
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long courseId
    ) {
        String csv = dashboardService.exportCsv(principal.id(), courseId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"adaptacode-curso-" + courseId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
                .body(csv);
    }
}
