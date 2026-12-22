package com.community.property.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

public final class StatsDtos {

    @Data
    @Builder
    public static class DashboardSummary {
        private BigDecimal receivableTotal;
        private BigDecimal receivedTotal;
        private BigDecimal pendingTotal;
        private BigDecimal arrearsTotal;
        private long arrearsCount;
        private BigDecimal todayReceived;
        private long todayPaymentCount;
        private long billCount;
        private long pendingOrderCount;
        private long urgentOrderCount;
        private long completedOrderCount;
        private BigDecimal completionRate;
        private List<TrendPoint> monthTrend;
        private List<Distribution> billStatusDistribution;
        private List<Distribution> payMethodDistribution;
        private List<Distribution> repairTypeDistribution;
    }

    @Data
    @Builder
    public static class TrendPoint {
        private String period;
        private BigDecimal receivable;
        private BigDecimal received;
    }

    @Data
    @Builder
    public static class Distribution {
        private String key;
        private String label;
        private long count;
        private BigDecimal amount;
    }

    @Data
    @Builder
    public static class PaymentStatistics {
        private BigDecimal totalAmount;
        private BigDecimal onlineAmount;
        private BigDecimal cashAmount;
        private BigDecimal otherAmount;
        private BigDecimal refundAmount;
        private long paymentCount;
        private List<DailyPoint> dailyTrend;
        private List<Distribution> methodRows;
        private List<OperatorRow> operatorRows;
    }

    @Data
    @Builder
    public static class DailyPoint {
        private String date;
        private BigDecimal amount;
        private long count;
    }

    @Data
    @Builder
    public static class OperatorRow {
        private String operatorName;
        private BigDecimal amount;
        private long count;
    }

    @Data
    @Builder
    public static class RepairStatistics {
        private long total;
        private long urgentCount;
        private long completedCount;
        private BigDecimal completionRate;
        private BigDecimal avgHandleHours;
        private long timeoutCount;
        private List<Distribution> statusRows;
        private List<Distribution> typeRows;
        private List<AssigneeRow> assigneeRows;
    }

    @Data
    @Builder
    public static class AssigneeRow {
        private String assigneeName;
        private long count;
        private long completedCount;
        private BigDecimal avgHandleHours;
    }

    @Data
    @Builder
    public static class ReconcileReport {
        private String startDate;
        private String endDate;
        private BigDecimal receivableAmount;
        private BigDecimal receivedAmount;
        private BigDecimal pendingAmount;
        private BigDecimal onlineAmount;
        private BigDecimal cashAmount;
        private BigDecimal otherAmount;
        private BigDecimal refundAmount;
        private BigDecimal verifiedAmount;
        private BigDecimal discountAmount;
        private BigDecimal lateFeeAmount;
    }
}
