package com.community.property.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.util.List;

public final class AuthDtos {

    public record LoginRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password) {
    }

    public record WechatLoginRequest(String code, String phone) {
    }

    public record PasswordRequest(
            @NotBlank(message = "原密码不能为空") String oldPassword,
            @NotBlank(message = "新密码不能为空") @Size(min = 6, max = 32, message = "密码长度为 6-32 位") String newPassword) {
    }

    @Data
    @Builder
    public static class UserInfo {
        private Long id;
        private String username;
        private String realName;
        private String phone;
        private Long ownerId;
        private List<String> roles;
        private List<String> permissions;
    }

    @Data
    @Builder
    public static class LoginResponse {
        private String token;
        private String tokenType;
        private long expiresIn;
        private UserInfo user;
    }
}
