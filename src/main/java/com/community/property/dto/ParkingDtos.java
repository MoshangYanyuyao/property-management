package com.community.property.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ParkingDtos {

    public record ParkingSaveRequest(
            @NotNull(message = "绑定房屋不能为空") Long houseId,
            @NotBlank(message = "车位编号不能为空") String spaceNo,
            String parkingType,
            @DecimalMin(value = "0", message = "车位月租不能为负数") BigDecimal monthlyFee,
            String status,
            String remark) {
    }

    @Data
    @Builder
    public static class ParkingView {
        private Long id;
        private Long houseId;
        private String houseNo;
        private String communityName;
        private Long ownerId;
        private String ownerName;
        private String ownerPhoneMasked;
        private String spaceNo;
        private String parkingType;
        private String parkingTypeLabel;
        private BigDecimal monthlyFee;
        private String status;
        private String statusLabel;
        private String remark;
        private LocalDateTime createdAt;
    }
}
