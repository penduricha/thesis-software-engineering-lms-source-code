package com.example.backend_service.dto;

import com.example.backend_service.domain.SubjectArea;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public final class CourseDtos {

    private CourseDtos() {
    }

    public record CourseResponse(
            Long courseId,
            String courseCode,
            String className,
            String courseName,
            SubjectArea subjectArea,
            String subjectDisplayName,
            int semester,
            int startYear,
            int endYear,
            long studentCount
    ) {
    }

    public record CreateCourseRequest(
            @NotBlank(message = "Mã học phần không được để trống.")
            String courseCode,
            @NotBlank(message = "Tên lớp không được để trống.")
            String className,
            @NotBlank(message = "Tên môn học không được để trống.")
            String courseName,
            @NotNull(message = "Nhóm môn học không được để trống.")
            SubjectArea subjectArea,
            @Min(1) @Max(3)
            int semester,
            @Min(2020) @Max(2100)
            int startYear
    ) {
    }

    public record StudentSummaryResponse(
            String studentId,
            String lastName,
            String firstName,
            String fullName,
            String gender,
            LocalDate dateOfBirth
    ) {
    }

    public record CourseDetailResponse(
            CourseResponse course,
            List<StudentSummaryResponse> students
    ) {
    }
}
