package com.community.property.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class RepairDtos {

    public record CreateRequest(
            @NotNull(message = "报修房屋不能为空") Long houseId,
            @NotBlank(message = "报修类型不能为空") String repairType,
            @NotBlank(message = "问题描述不能为空") String description,
            String urgency,
            String contactName,
            String contactPhone,
            LocalDateTime expectTime,
            List<String> images) {
    }

    public record AssignRequest(
            @NotNull(message = "维修人员不能为空") Long assigneeId,
            String dispatchRemark) {
    }

    public record StatusRequest(
            @NotBlank(message = "目标状态不能为空") String status,
            String remark,
            Long assigneeId) {
    }

    public record FinishRequest(
            BigDecimal materialFee,
            BigDecimal laborFee,
            BigDecimal otherFee,
            String itemDesc,
            String remark,
            List<String> images) {
    }

    public record AcceptRequest(
            @NotNull(message = "验收结论不能为空") Boolean accepted,
            Integer rating,
            String comment) {
    }

    public record FeeConfirmRequest(String remark) {
    }

    @Data
    @Builder
    public static class RepairOrderView {
        private Long id;
        private String orderNo;
        private Long houseId;
        private String houseNo;
        private String communityName;
        private Long ownerId;
        private String ownerName;
        private String maskedPhone;
        private String repairType;
        private String repairTypeLabel;
        private String description;
        private String urgency;
        private String urgencyLabel;
        private String status;
        private String statusLabel;
        private Long assigneeId;
        private String assigneeName;
        private String contactName;
        private String contactPhone;
        private LocalDateTime expectTime;
        private List<String> images;
        private String dispatchRemark;
        private String rejectReason;
        private LocalDateTime createdAt;
        private LocalDateTime finishTime;
        private BigDecimal totalFee;
        private Integer feeConfirmed;
        private Long billId;
        private String billNo;
        private String billStatus;
        private Integer rating;
        private String acceptComment;
        private String source;
        private List<RepairLogView> logs;
        private RepairFeeView fee;
        private List<AttachmentView> attachments;
        private boolean canAccept;
    }

    @Data
    @Builder
    public static class RepairLogView {
        private Long id;
        private String action;
        private String actionLabel;
        private String fromStatus;
        private String fromStatusLabel;
        private String toStatus;
        private String toStatusLabel;
        private Long operatorId;
        private String operatorName;
        private String remark;
        private List<String> images;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class RepairFeeView {
        private BigDecimal materialFee;
        private BigDecimal laborFee;
        private BigDecimal otherFee;
        private BigDecimal totalFee;
        private String itemDesc;
        private Integer confirmed;
        private String confirmName;
        private LocalDateTime confirmAt;
    }

    @Data
    @Builder
    public static class AttachmentView {
        private Long id;
        private String fileUrl;
        private String fileType;
    }

    @Data
    @Builder
    public static class WorkerView {
        private Long id;
        private String name;
        private String phone;
        private Integer externalFlag;
        private String remark;
    }
}
