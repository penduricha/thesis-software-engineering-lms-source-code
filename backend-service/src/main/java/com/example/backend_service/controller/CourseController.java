package com.example.backend_service.controller;

import com.example.backend_service.dto.CourseDtos.*;
import com.example.backend_service.security.AuthenticatedUser;
import com.example.backend_service.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    @GetMapping
    public ResponseEntity<List<CourseResponse>> listCourses(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(courseService.listCoursesForUser(user));
    }

    @GetMapping("/{courseId}")
    public ResponseEntity<CourseDetailResponse> getCourseDetail(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long courseId
    ) {
        return ResponseEntity.ok(courseService.getCourseDetail(user, courseId));
    }

    @PostMapping
    public ResponseEntity<CourseResponse> createCourse(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateCourseRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(user, request));
    }
}
