package com.community.property.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class BillDtos {

    public record GenerateRequest(
            @NotBlank(message = "账期不能为空") @Pattern(regexp = "\\d{4}-\\d{2}", message = "账期格式应为 yyyy-MM") String period,
            List<Long> feeItemIds,
            Long communityId,
            Long buildingId) {
    }

    public record AdjustRequest(BigDecimal discountAmount, BigDecimal lateFee, String reason) {
    }

    public record VoidRequest(@NotBlank(message = "作废原因不能为空") String reason) {
    }

    @Data
    @Builder
    public static class GenerateResult {
        private int generatedCount;
        private int skippedCount;
        private BigDecimal totalAmount;
        private String period;
    }

    @Data
    @Builder
    public static class BillView {
        private Long id;
        private String billNo;
        private Long houseId;
        private String houseNo;
        private String communityName;
        private String buildingName;
        private Long ownerId;
        private String ownerName;
        private String maskedPhone;
        private Long feeItemId;
        private String feeItemName;
        private String period;
        private BigDecimal area;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private BigDecimal principalAmount;
        private BigDecimal lateFee;
        private BigDecimal discountAmount;
        private BigDecimal receivableAmount;
        private BigDecimal paidAmount;
        private BigDecimal pendingAmount;
        private String status;
        private String statusLabel;
        private LocalDate dueDate;
        private LocalDateTime generatedAt;
        private String generateType;
        private Long repairOrderId;
        private String repairOrderNo;
        private String remark;
        private Long overdueDays;
        private List<BillDetailView> details;
        private List<BillPaymentBrief> payments;
    }

    @Data
    @Builder
    public static class BillDetailView {
        private Long id;
        private String itemName;
        private String sourceType;
        private String sourceLabel;
        private Long sourceId;
        private String sourceNo;
        private BigDecimal quantity;
        private BigDecimal unitPrice;
        private BigDecimal amount;
        private String calcDesc;
    }

    @Data
    @Builder
    public static class BillPaymentBrief {
        private Long paymentId;
        private String paymentNo;
        private BigDecimal amount;
        private String payMethod;
        private String payMethodLabel;
        private LocalDateTime payTime;
        private Long receiptId;
    }
}
