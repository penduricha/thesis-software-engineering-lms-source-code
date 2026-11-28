package com.example.backend_service.service;

import com.example.backend_service.domain.Course;
import com.example.backend_service.domain.Lecturer;
import com.example.backend_service.domain.Student;
import com.example.backend_service.domain.UserRole;
import com.example.backend_service.dto.AuthDtos.ChangePasswordRequest;
import com.example.backend_service.dto.AuthDtos.LoginRequest;
import com.example.backend_service.dto.AuthDtos.LoginResponse;
import com.example.backend_service.dto.AuthDtos.UserProfileResponse;
import com.example.backend_service.exception.BadRequestException;
import com.example.backend_service.exception.ResourceNotFoundException;
import com.example.backend_service.repository.LecturerRepository;
import com.example.backend_service.repository.StudentRepository;
import com.example.backend_service.security.AuthenticatedUser;
import com.example.backend_service.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final LecturerRepository lecturerRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(
            LecturerRepository lecturerRepository,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.lecturerRepository = lecturerRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req) {
        String rawId = req.username().trim();

        if (req.role() == UserRole.LECTURER) {
            Lecturer lecturer = findLecturerFlexible(rawId)
                    .orElseThrow(() -> new BadRequestException("Sai mã giảng viên hoặc mật khẩu."));
            if (!passwordEncoder.matches(req.password(), lecturer.getPasswordHash())) {
                throw new BadRequestException("Sai mã giảng viên hoặc mật khẩu.");
            }
            AuthenticatedUser principal = new AuthenticatedUser(
                    lecturer.getLecturerId(),
                    UserRole.LECTURER,
                    lecturer.getFullName()
            );
            String token = jwtTokenProvider.createToken(principal);
            UserProfileResponse profile = new UserProfileResponse(
                    lecturer.getLecturerId(),
                    UserRole.LECTURER,
                    lecturer.getFullName(),
                    lecturer.getEmail(),
                    null,
                    null,
                    null
            );
            return new LoginResponse(token, "Bearer", profile);
        }

        Student student = studentRepository.findByIdWithCourse(rawId)
                .orElseThrow(() -> new BadRequestException("Sai mã số sinh viên hoặc mật khẩu."));
        if (!passwordEncoder.matches(req.password(), student.getPasswordHash())) {
            throw new BadRequestException("Sai mã số sinh viên hoặc mật khẩu.");
        }
        Course course = student.getCourse();
        AuthenticatedUser principal = new AuthenticatedUser(
                student.getStudentId(),
                UserRole.STUDENT,
                student.getFullName()
        );
        String token = jwtTokenProvider.createToken(principal);
        UserProfileResponse profile = new UserProfileResponse(
                student.getStudentId(),
                UserRole.STUDENT,
                student.getFullName(),
                null,
                course.getCourseId(),
                course.getCourseName(),
                course.getClassName()
        );
        return new LoginResponse(token, "Bearer", profile);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(AuthenticatedUser user) {
        if (user.isLecturer()) {
            Lecturer lecturer = lecturerRepository.findById(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên."));
            return new UserProfileResponse(
                    lecturer.getLecturerId(),
                    UserRole.LECTURER,
                    lecturer.getFullName(),
                    lecturer.getEmail(),
                    null,
                    null,
                    null
            );
        }
        Student student = studentRepository.findByIdWithCourse(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin sinh viên."));
        Course c = student.getCourse();
        return new UserProfileResponse(
                student.getStudentId(),
                UserRole.STUDENT,
                student.getFullName(),
                null,
                c.getCourseId(),
                c.getCourseName(),
                c.getClassName()
        );
    }

    @Transactional
    public void changePassword(AuthenticatedUser user, ChangePasswordRequest req) {
        if (user.isLecturer()) {
            Lecturer lecturer = lecturerRepository.findById(user.userId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giảng viên."));
            if (!passwordEncoder.matches(req.currentPassword(), lecturer.getPasswordHash())) {
                throw new BadRequestException("Mật khẩu hiện tại không chính xác.");
            }
            lecturer.setPasswordHash(passwordEncoder.encode(req.newPassword()));
            lecturerRepository.save(lecturer);
            return;
        }

        Student student = studentRepository.findById(user.userId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sinh viên."));
        if (!passwordEncoder.matches(req.currentPassword(), student.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu hiện tại không chính xác.");
        }
        student.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        studentRepository.save(student);
    }

    private Optional<Lecturer> findLecturerFlexible(String rawId) {
        Optional<Lecturer> exact = lecturerRepository.findById(rawId);
        if (exact.isPresent()) {
            return exact;
        }
        if (rawId.startsWith("0") && rawId.length() > 1) {
            String stripped = rawId.substring(1);
            Optional<Lecturer> byStripped = lecturerRepository.findById(stripped);
            if (byStripped.isPresent()) {
                return byStripped;
            }
            return lecturerRepository.findById("GV" + stripped);
        }
        return lecturerRepository.findById("GV" + rawId);
    }
}
