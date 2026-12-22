package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.UserDtos;
import com.community.property.entity.SysOperationLog;
import com.community.property.security.SecurityUtils;
import com.community.property.service.LogService;
import com.community.property.service.NoticeService;
import com.community.property.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final LogService logService;
    private final NoticeService noticeService;

    // ---------------- 用户 ----------------

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:view')")
    public ApiResponse<PageResult<UserDtos.UserView>> users(@RequestParam(required = false) String keyword,
                                                            @RequestParam(required = false) String roleCode,
                                                            @RequestParam(defaultValue = "1") long page,
                                                            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(userService.pageUsers(keyword, roleCode, page, size));
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('user:save')")
    public ApiResponse<Long> createUser(@Valid @RequestBody UserDtos.UserSaveRequest request) {
        return ApiResponse.ok(userService.saveUser(request));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:save')")
    public ApiResponse<Void> updateUser(@PathVariable Long id, @Valid @RequestBody UserDtos.UserSaveRequest request) {
        userService.updateUser(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user:save')")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ApiResponse.ok();
    }

    // ---------------- 角色与权限 ----------------

    @GetMapping("/roles")
    @PreAuthorize("hasAnyAuthority('role:view','user:view')")
    public ApiResponse<List<UserDtos.RoleView>> roles() {
        return ApiResponse.ok(userService.roles());
    }

    @PutMapping("/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('role:save')")
    public ApiResponse<Void> assignPermissions(@PathVariable Long id,
                                              @RequestBody UserDtos.RolePermissionRequest request) {
        userService.assignPermissions(id, request.permissionIds());
        return ApiResponse.ok();
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAnyAuthority('role:view','user:view')")
    public ApiResponse<List<UserDtos.PermissionView>> permissions() {
        return ApiResponse.ok(userService.permissions());
    }

    // ---------------- 操作日志 ----------------

    @GetMapping("/logs")
    @PreAuthorize("hasAuthority('log:view')")
    public ApiResponse<PageResult<SysOperationLog>> logs(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String uri,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(logService.page(username, uri, result, start, end, page, size));
    }

    // ---------------- 站内通知 ----------------

    @GetMapping("/notices")
    public ApiResponse<PageResult<com.community.property.entity.Notice>> notices(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(noticeService.page(SecurityUtils.currentUserId(), unreadOnly, page, size));
    }

    @GetMapping("/notices/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount() {
        return ApiResponse.ok(Map.of("count", noticeService.unreadCount(SecurityUtils.currentUserId())));
    }

    @PostMapping("/notices/{id}/read")
    public ApiResponse<Void> readNotice(@PathVariable Long id) {
        noticeService.markRead(SecurityUtils.currentUserId(), id);
        return ApiResponse.ok();
    }
}
