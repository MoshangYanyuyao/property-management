package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.dto.AuthDtos;
import com.community.property.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthDtos.LoginResponse> login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/wechat-login")
    public ApiResponse<AuthDtos.LoginResponse> wechatLogin(@RequestBody AuthDtos.WechatLoginRequest request) {
        return ApiResponse.ok(authService.wechatLogin(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        // JWT 无状态，登出由前端清除令牌即可，此处保留接口用于记录审计日志
        return ApiResponse.ok();
    }

    @GetMapping("/info")
    public ApiResponse<AuthDtos.UserInfo> info() {
        return ApiResponse.ok(authService.currentUserInfo());
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody AuthDtos.PasswordRequest request) {
        authService.changePassword(request);
        return ApiResponse.ok();
    }
}
