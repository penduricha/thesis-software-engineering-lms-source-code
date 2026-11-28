package com.example.backend_service.security;

import com.example.backend_service.domain.UserRole;

public record AuthenticatedUser(
        String userId,
        UserRole role,
        String fullName
) {
    public boolean isLecturer() {
        return role == UserRole.LECTURER;
    }

    public boolean isStudent() {
        return role == UserRole.STUDENT;
    }
}
