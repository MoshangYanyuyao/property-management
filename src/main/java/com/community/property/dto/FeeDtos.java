package com.community.property.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class FeeDtos {

    public record FeeItemRequest(
            @NotBlank(message = "收费项目编码不能为空") String code,
            @NotBlank(message = "收费项目名称不能为空") String name,
            @NotBlank(message = "计费方式不能为空") String calcMode,
            BigDecimal unitPrice,
            String unit,
            String cycle,
            String ladderRule,
            BigDecimal lateFeeRate,
            String status,
            String remark) {
    }

    public record FeeRuleRequest(
            @NotNull(message = "收费项目不能为空") Long feeItemId,
            Long communityId,
            Long buildingId,
            @NotBlank(message = "计费方式不能为空") String calcMode,
            BigDecimal unitPrice,
            String cycle,
            String ladderRule,
            BigDecimal lateFeeRate,
            LocalDate effectiveDate,
            String status) {
    }

    @Data
    @Builder
    public static class FeeItemView {
        private Long id;
        private String code;
        private String name;
        private String calcMode;
        private String calcModeLabel;
        private BigDecimal unitPrice;
        private String unit;
        private String cycle;
        private String ladderRule;
        private BigDecimal lateFeeRate;
        private String status;
        private String remark;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class FeeRuleView {
        private Long id;
        private Long feeItemId;
        private String feeItemName;
        private Long communityId;
        private String communityName;
        private Long buildingId;
        private String buildingName;
        private String calcMode;
        private BigDecimal unitPrice;
        private String cycle;
        private String ladderRule;
        private BigDecimal lateFeeRate;
        private LocalDate effectiveDate;
        private String status;
    }
}
