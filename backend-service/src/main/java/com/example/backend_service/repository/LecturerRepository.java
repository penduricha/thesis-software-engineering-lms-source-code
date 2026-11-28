package com.example.backend_service.repository;

import com.example.backend_service.domain.Lecturer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LecturerRepository extends JpaRepository<Lecturer, String> {
}
