package com.community.property.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

public final class UserDtos {

    public record UserSaveRequest(
            @NotBlank(message = "用户名不能为空") String username,
            String password,
            @NotBlank(message = "姓名不能为空") String realName,
            String phone,
            String status,
            List<String> roleCodes,
            Long ownerId,
            Integer externalFlag,
            String remark) {
    }

    public record RolePermissionRequest(List<Long> permissionIds) {
    }

    @Data
    @Builder
    public static class UserView {
        private Long id;
        private String username;
        private String realName;
        private String phone;
        private String maskedPhone;
        private String status;
        private Long ownerId;
        private List<String> roleCodes;
        private String roleNames;
        private Integer externalFlag;
        private String remark;
        private LocalDateTime lastLoginAt;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class RoleView {
        private Long id;
        private String code;
        private String name;
        private String remark;
        private List<Long> permissionIds;
    }

    @Data
    @Builder
    public static class PermissionView {
        private Long id;
        private String code;
        private String name;
        private String type;
        private Long parentId;
        private String path;
        private Integer sortNo;
    }
}
