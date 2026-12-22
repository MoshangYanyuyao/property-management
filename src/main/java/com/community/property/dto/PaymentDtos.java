package com.community.property.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

public final class PaymentDtos {

    public record OnlinePayRequest(
            @NotNull(message = "账单不能为空") Long billId,
            @NotNull(message = "缴费金额不能为空") @DecimalMin(value = "0.01", message = "缴费金额必须大于 0") BigDecimal amount) {
    }

    public record MockCallbackRequest(
            @NotNull(message = "缴费流水号不能为空") String paymentNo,
            @NotNull(message = "回调金额不能为空") BigDecimal amount,
            String status,
            String callbackTime) {
    }

    public record CashPayRequest(
            @NotNull(message = "账单不能为空") Long billId,
            @NotNull(message = "实收金额不能为空") @DecimalMin(value = "0.01", message = "实收金额必须大于 0") BigDecimal amount,
            LocalDateTime payTime,
            String payerName,
            String remark) {
    }

    public record RefundRequest(
            @NotNull(message = "退款金额不能为空") @DecimalMin(value = "0.01", message = "退款金额必须大于 0") BigDecimal amount,
            String reason) {
    }

    @Data
    @Builder
    public static class OnlinePayResponse {
        private String paymentNo;
        private String billNo;
        private BigDecimal amount;
        private Map<String, String> payParams;
    }

    @Data
    @Builder
    public static class CallbackResult {
        private String paymentNo;
        private String payStatus;
        private Long billId;
        private String billStatus;
        private Long receiptId;
        private boolean idempotent;
    }

    @Data
    @Builder
    public static class PaymentView {
        private Long id;
        private String paymentNo;
        private Long billId;
        private String billNo;
        private String houseNo;
        private String ownerName;
        private BigDecimal amount;
        private String payMethod;
        private String payMethodLabel;
        private String payStatus;
        private String payStatusLabel;
        private LocalDateTime payTime;
        private String payerName;
        private String operatorName;
        private String remark;
        private Long receiptId;
        private BigDecimal refundedAmount;
        private LocalDateTime createdAt;
    }

    @Data
    @Builder
    public static class ReceiptView {
        private Long id;
        private String receiptNo;
        private String paymentNo;
        private Long billId;
        private String billNo;
        private String ownerName;
        private String houseNo;
        private String feeItemName;
        private String period;
        private BigDecimal amount;
        private String amountCn;
        private String payMethod;
        private String payMethodLabel;
        private String payee;
        private LocalDateTime payTime;
        private Integer printCount;
        private LocalDateTime lastPrintAt;
        private String lastPrintName;
        private LocalDateTime createdAt;
    }
}
