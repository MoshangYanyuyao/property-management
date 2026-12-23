package com.community.property.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class HouseDtos {

    public record HouseSaveRequest(
            @NotNull(message = "所属小区不能为空") Long communityId,
            /** 楼栋由房屋编号解析得出，前端可不传 */
            Long buildingId,
            @NotBlank(message = "房号不能为空") String houseNo,
            String unitNo,
            Integer floorNo,
            String roomNo,
            @NotNull(message = "建筑面积不能为空") @DecimalMin(value = "0.01", message = "建筑面积必须大于 0") BigDecimal area,
            String houseType,
            String status,
            String parkingNo) {
    }

    public record OwnerSaveRequest(
            @NotBlank(message = "业主姓名不能为空") String name,
            @NotBlank(message = "手机号不能为空") String phone,
            String idCard,
            String remark) {
    }

    public record BindRequest(
            @NotNull(message = "业主不能为空") Long ownerId,
            @NotNull(message = "房屋不能为空") Long houseId,
            String relation,
            Integer primaryFlag) {
    }

    public record SelfBindRequest(
            @NotBlank(message = "房号不能为空") String houseNo,
            @NotBlank(message = "姓名不能为空") String name,
            @NotBlank(message = "手机号不能为空") String phone) {
    }

    @Data
    @Builder
    public static class HouseView {
        private Long id;
        private Long communityId;
        private String communityName;
        private Long buildingId;
        private String buildingName;
        private String houseNo;
        private String unitNo;
        private Integer floorNo;
        private String roomNo;
        private BigDecimal area;
        private String houseType;
        private String status;
        private String statusLabel;
        private String parkingNo;
        /** 该房屋绑定车位数（一户可多车位） */
        private long parkingCount;
        private String ownerNames;
        private List<OwnerBrief> owners;
    }

    @Data
    @Builder
    public static class OwnerBrief {
        private Long ownerId;
        private String ownerName;
        /** 完整手机号，仅管理员可见 */
        private String phone;
        /** 脱敏手机号，所有人可见 */
        private String maskedPhone;
        private String relation;
        private Integer primaryFlag;
        private String status;
    }

    @Data
    @Builder
    public static class OwnerView {
        private Long id;
        private String name;
        private String phone;
        private String maskedPhone;
        private String idCardMasked;
        private String remark;
        private Integer houseCount;
        private List<OwnerHouseBrief> houses;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class OwnerHouseBrief {
        private Long houseId;
        private String houseNo;
        private String communityName;
        private String relation;
        private Integer primaryFlag;
        private String status;
        private BigDecimal area;
    }

    @Data
    @Builder
    public static class CommunityView {
        private Long id;
        private String name;
        private String address;
    }

    @Data
    @Builder
    public static class BuildingView {
        private Long id;
        private Long communityId;
        private String name;
    }
}
