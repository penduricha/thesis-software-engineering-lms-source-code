package com.example.backend_service.repository;

import com.example.backend_service.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, String> {

    @Query("SELECT s FROM Student s JOIN FETCH s.course WHERE s.studentId = :studentId")
    Optional<Student> findByIdWithCourse(@Param("studentId") String studentId);

    List<Student> findByCourse_CourseIdOrderByFirstNameAscLastNameAsc(Long courseId);

    long countByCourse_CourseId(Long courseId);
}
