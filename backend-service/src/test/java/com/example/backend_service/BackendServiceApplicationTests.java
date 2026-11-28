package com.example.backend_service;

import com.example.backend_service.data_init.DataInitializer;
import com.example.backend_service.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("dev")
class BackendServiceApplicationTests {

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private LecturerRepository lecturerRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private ProblemRepository problemRepository;

    @Autowired
    private ContestRepository contestRepository;

    @Autowired
    private SubmissionRepository submissionRepository;

    @Test
    void contextLoadsAndAutoSeedsWhenEmptyAndRemainsIdempotent() {
        assertEquals(4L, lecturerRepository.count());
        assertEquals(4L, courseRepository.count());
        assertEquals(16L, studentRepository.count());
        assertEquals(8L, problemRepository.count());
        assertEquals(4L, contestRepository.count());
        assertEquals(5L, submissionRepository.count());

        // Gọi lại lần 2 khi bảng đã có dữ liệu => bỏ qua hoàn toàn, không nhân đôi bản ghi
        dataInitializer.initializeData();
        assertEquals(4L, lecturerRepository.count());
        assertEquals(16L, studentRepository.count());
    }
}
