package com.example.backend_service.dto;

import com.example.backend_service.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "Mã đăng nhập không được để trống.")
            String username,
            @NotBlank(message = "Mật khẩu không được để trống.")
            String password,
            @NotNull(message = "Vai trò đăng nhập không được để trống (LECTURER hoặc STUDENT).")
            UserRole role
    ) {
    }

    public record UserProfileResponse(
            String userId,
            UserRole role,
            String fullName,
            String email,
            Long courseId,
            String courseName,
            String className
    ) {
    }

    public record LoginResponse(
            String accessToken,
            String tokenType,
            UserProfileResponse user
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Mật khẩu hiện tại không được để trống.")
            String currentPassword,
            @NotBlank(message = "Mật khẩu mới không được để trống.")
            @Size(min = 6, max = 64, message = "Mật khẩu mới phải từ 6 đến 64 ký tự.")
            String newPassword
    ) {
    }
}
