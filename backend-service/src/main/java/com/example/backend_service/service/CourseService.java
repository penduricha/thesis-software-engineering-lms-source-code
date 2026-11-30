package com.example.backend_service.service;

import com.example.backend_service.domain.Course;
import com.example.backend_service.domain.Lecturer;
import com.example.backend_service.domain.Student;
import com.example.backend_service.dto.CourseDtos.CourseDetailResponse;
import com.example.backend_service.dto.CourseDtos.CourseResponse;
import com.example.backend_service.dto.CourseDtos.CreateCourseRequest;
import com.example.backend_service.dto.CourseDtos.StudentSummaryResponse;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.exception.ForbiddenActionException;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.repository.CourseRepository;
import com.example.backend_service.repository.LecturerRepository;
import com.example.backend_service.repository.StudentRepository;
import com.example.backend_service.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final LecturerRepository lecturerRepository;
    private final StudentRepository studentRepository;

    public CourseService(
            CourseRepository courseRepository,
            LecturerRepository lecturerRepository,
            StudentRepository studentRepository
    ) {
        this.courseRepository = courseRepository;
        this.lecturerRepository = lecturerRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listCoursesForUser(AuthenticatedUser user) {
        if (user.isLecturer()) {
            List<Course> assigned = courseRepository.findByLecturerId(user.userId());
            List<Course> source = assigned.isEmpty() ? courseRepository.findAll() : assigned;
            return source.stream().map(this::toCourseResponse).toList();
        }

        Student student = studentRepository.findByIdWithCourse(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
        return List.of(toCourseResponse(student.getCourse()));
    }

    @Transactional(readOnly = true)
    public CourseDetailResponse getCourseDetail(AuthenticatedUser user, Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học phần #" + courseId));

        if (user.isStudent()) {
            Student st = studentRepository.findByIdWithCourse(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
            if (!st.getCourse().getCourseId().equals(courseId)) {
                throw new ForbiddenActionException("Bạn không thuộc lớp học phần này.");
            }
        }

        List<StudentSummaryResponse> students = studentRepository
                .findByCourse_CourseIdOrderByFirstNameAscLastNameAsc(courseId)
                .stream()
                .map(s -> new StudentSummaryResponse(
                        s.getStudentId(),
                        s.getLastName(),
                        s.getFirstName(),
                        s.getFullName(),
                        s.getGender(),
                        s.getDateOfBirth()
                ))
                .toList();

        return new CourseDetailResponse(toCourseResponse(course), students);
    }

    @Transactional
    public CourseResponse createCourse(AuthenticatedUser user, CreateCourseRequest req) {
        if (!user.isLecturer()) {
            throw new ForbiddenActionException("Chỉ giảng viên mới được tạo lớp học phần.");
        }
        String code = req.courseCode().trim().toUpperCase();
        if (courseRepository.existsByCourseCodeIgnoreCase(code)) {
            throw new BadRequestException("Mã lớp học phần '" + code + "' đã tồn tại.");
        }
        Lecturer lecturer = lecturerRepository.findById(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên."));

        Course course = new Course();
        course.setCourseCode(code);
        course.setClassName(req.className().trim());
        course.setCourseName(req.courseName().trim());
        course.setSubjectArea(req.subjectArea());
        course.setSemester(req.semester());
        course.setStartYear(req.startYear());
        course.setEndYear(req.startYear() + 1);
        course.getLecturers().add(lecturer);

        Course saved = courseRepository.save(course);
        return toCourseResponse(saved);
    }

    private CourseResponse toCourseResponse(Course c) {
        long count = studentRepository.countByCourse_CourseId(c.getCourseId());
        return new CourseResponse(
                c.getCourseId(),
                c.getCourseCode(),
                c.getClassName(),
                c.getCourseName(),
                c.getSubjectArea(),
                c.getSubjectArea().getDisplayName(),
                c.getSemester(),
                c.getStartYear(),
                c.getEndYear(),
                count
        );
    }
}
