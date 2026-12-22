package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.community.property.dto.StatsDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.Payment;
import com.community.property.entity.RepairOrder;
import com.community.property.enums.BillStatus;
import com.community.property.enums.PayMethod;
import com.community.property.enums.RepairStatus;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.PaymentMapper;
import com.community.property.mapper.RepairOrderMapper;
import com.community.property.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计与对账：首页看板、缴费统计、工单统计、对账报表
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BillMapper billMapper;
    private final PaymentMapper paymentMapper;
    private final RepairOrderMapper repairOrderMapper;
    private final com.community.property.mapper.SysUserMapper userMapper;

    public StatsDtos.DashboardSummary dashboard() {
        QueryWrapper<Bill> validBills = new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name());
        BigDecimal receivable = MoneyUtils.scale(billMapper.sumReceivable(validBills));
        QueryWrapper<Bill> paidWrapper = new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name());
        BigDecimal received = MoneyUtils.scale(billMapper.sumPaid(paidWrapper));

        QueryWrapper<Bill> arrearsWrapper = new QueryWrapper<Bill>()
                .eq("deleted", 0)
                .in("status", BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt("due_date", LocalDate.now());
        BigDecimal arrearsReceivable = MoneyUtils.scale(billMapper.sumReceivable(arrearsWrapper));
        QueryWrapper<Bill> arrearsPaidWrapper = new QueryWrapper<Bill>()
                .eq("deleted", 0)
                .in("status", BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt("due_date", LocalDate.now());
        BigDecimal arrearsPaid = MoneyUtils.scale(billMapper.sumPaid(arrearsPaidWrapper));
        BigDecimal arrears = MoneyUtils.scale(arrearsReceivable.subtract(arrearsPaid));
        long arrearsCount = billMapper.selectCount(new LambdaQueryWrapper<Bill>()
                .in(Bill::getStatus, BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt(Bill::getDueDate, LocalDate.now()));

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        QueryWrapper<Payment> todayWrapper = new QueryWrapper<Payment>()
                .eq("pay_status", "SUCCESS").ge("pay_time", todayStart);
        BigDecimal todayReceived = MoneyUtils.scale(paymentMapper.sumAmount(todayWrapper));
        long todayPaymentCount = paymentMapper.selectCount(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getPayStatus, "SUCCESS")
                .ge(Payment::getPayTime, todayStart));

        long billCount = billMapper.selectCount(null);
        long pendingOrderCount = repairOrderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .in(RepairOrder::getStatus, RepairStatus.PENDING.name(), RepairStatus.ASSIGNED.name(),
                        RepairStatus.ACCEPTED.name(), RepairStatus.PROCESSING.name()));
        long urgentOrderCount = repairOrderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getUrgency, "URGENT")
                .notIn(RepairOrder::getStatus, RepairStatus.COMPLETED.name(),
                        RepairStatus.REJECTED.name(), RepairStatus.CANCELLED.name()));
        long completedOrderCount = repairOrderMapper.selectCount(new LambdaQueryWrapper<RepairOrder>()
                .eq(RepairOrder::getStatus, RepairStatus.COMPLETED.name()));
        long orderTotal = repairOrderMapper.selectCount(null);
        BigDecimal completionRate = orderTotal == 0 ? MoneyUtils.zero()
                : BigDecimal.valueOf(completedOrderCount * 100L)
                .divide(BigDecimal.valueOf(orderTotal), 2, RoundingMode.HALF_UP);

        YearMonth start = YearMonth.now().minusMonths(5);
        List<Map<String, Object>> trendRows = billMapper.selectPeriodTrend(start.toString());
        Map<String, StatsDtos.TrendPoint> trend = new LinkedHashMap<>();
        for (int i = 0; i < 6; i++) {
            String period = start.plusMonths(i).toString();
            trend.put(period, StatsDtos.TrendPoint.builder()
                    .period(period).receivable(MoneyUtils.zero()).received(MoneyUtils.zero()).build());
        }
        for (Map<String, Object> row : trendRows) {
            String period = str(row, "period");
            StatsDtos.TrendPoint point = trend.get(period);
            if (point != null) {
                point.setReceivable(MoneyUtils.scale(dec(row, "receivable")));
                point.setReceived(MoneyUtils.scale(dec(row, "received")));
            }
        }

        List<StatsDtos.Distribution> billStatusRows = billMapper.countGroupByStatus().stream()
                .map(row -> StatsDtos.Distribution.builder()
                        .key(str(row, "status"))
                        .label(BillStatus.labelOf(str(row, "status")))
                        .count(num(row, "cnt"))
                        .build())
                .sorted(Comparator.comparing(StatsDtos.Distribution::getKey))
                .toList();

        List<StatsDtos.Distribution> payMethodRows = paymentMapper.sumGroupByMethod().stream()
                .map(row -> StatsDtos.Distribution.builder()
                        .key(str(row, "payMethod"))
                        .label(payMethodLabel(str(row, "payMethod")))
                        .count(num(row, "cnt"))
                        .amount(MoneyUtils.scale(dec(row, "amount")))
                        .build())
                .toList();

        List<StatsDtos.Distribution> repairTypeRows = repairOrderMapper.countGroupByType().stream()
                .map(row -> StatsDtos.Distribution.builder()
                        .key(str(row, "repairType"))
                        .label(str(row, "repairType"))
                        .count(num(row, "cnt"))
                        .build())
                .toList();

        return StatsDtos.DashboardSummary.builder()
                .receivableTotal(receivable)
                .receivedTotal(received)
                .pendingTotal(MoneyUtils.scale(receivable.subtract(received)))
                .arrearsTotal(arrears)
                .arrearsCount(arrearsCount)
                .todayReceived(todayReceived)
                .todayPaymentCount(todayPaymentCount)
                .billCount(billCount)
                .pendingOrderCount(pendingOrderCount)
                .urgentOrderCount(urgentOrderCount)
                .completedOrderCount(completedOrderCount)
                .completionRate(completionRate)
                .monthTrend(new ArrayList<>(trend.values()))
                .billStatusDistribution(billStatusRows)
                .payMethodDistribution(payMethodRows)
                .repairTypeDistribution(repairTypeRows)
                .build();
    }

    public StatsDtos.PaymentStatistics paymentStatistics(LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().withDayOfMonth(1) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        List<Payment> payments = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getPayStatus, "SUCCESS")
                .ge(Payment::getPayTime, from.atStartOfDay())
                .le(Payment::getPayTime, to.atTime(23, 59, 59)));

        BigDecimal total = BigDecimal.ZERO;
        BigDecimal online = BigDecimal.ZERO;
        BigDecimal cash = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        BigDecimal refund = BigDecimal.ZERO;
        Map<String, BigDecimal[]> daily = new HashMap<>();
        Map<String, BigDecimal[]> method = new LinkedHashMap<>();
        Map<String, BigDecimal[]> operator = new LinkedHashMap<>();
        Map<Long, String> userNames = userMapper.selectList(null).stream()
                .collect(java.util.stream.Collectors.toMap(
                        com.community.property.entity.SysUser::getId,
                        com.community.property.entity.SysUser::getRealName, (a, b) -> a));

        for (Payment payment : payments) {
            BigDecimal amount = MoneyUtils.scale(payment.getAmount());
            total = total.add(amount);
            if (PayMethod.WECHAT.name().equals(payment.getPayMethod())) {
                online = online.add(amount);
            } else if (PayMethod.CASH.name().equals(payment.getPayMethod())) {
                cash = cash.add(amount);
            } else {
                other = other.add(amount);
            }
            refund = refund.add(MoneyUtils.nullToZero(payment.getRefundedAmount()));

            String date = payment.getPayTime() == null ? "" : payment.getPayTime().toLocalDate().toString();
            accumulate(daily, date, amount);
            accumulate(method, payMethodLabel(payment.getPayMethod()), amount);
            String operatorName = payment.getOperatorId() == null ? "线上自助支付"
                    : userNames.getOrDefault(payment.getOperatorId(), "未知经办人");
            accumulate(operator, operatorName, amount);
        }

        List<StatsDtos.DailyPoint> dailyTrend = daily.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> StatsDtos.DailyPoint.builder()
                        .date(entry.getKey())
                        .amount(MoneyUtils.scale(entry.getValue()[0]))
                        .count(entry.getValue()[1].longValue())
                        .build())
                .toList();
        List<StatsDtos.Distribution> methodRows = method.entrySet().stream()
                .map(entry -> StatsDtos.Distribution.builder()
                        .key(entry.getKey())
                        .label(entry.getKey())
                        .amount(MoneyUtils.scale(entry.getValue()[0]))
                        .count(entry.getValue()[1].longValue())
                        .build())
                .toList();
        List<StatsDtos.OperatorRow> operatorRows = operator.entrySet().stream()
                .map(entry -> StatsDtos.OperatorRow.builder()
                        .operatorName(entry.getKey())
                        .amount(MoneyUtils.scale(entry.getValue()[0]))
                        .count(entry.getValue()[1].longValue())
                        .build())
                .toList();

        return StatsDtos.PaymentStatistics.builder()
                .totalAmount(MoneyUtils.scale(total))
                .onlineAmount(MoneyUtils.scale(online))
                .cashAmount(MoneyUtils.scale(cash))
                .otherAmount(MoneyUtils.scale(other))
                .refundAmount(MoneyUtils.scale(refund))
                .paymentCount(payments.size())
                .dailyTrend(dailyTrend)
                .methodRows(methodRows)
                .operatorRows(operatorRows)
                .build();
    }

    private void accumulate(Map<String, BigDecimal[]> map, String key, BigDecimal amount) {
        BigDecimal[] value = map.computeIfAbsent(key, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        value[0] = value[0].add(amount);
        value[1] = value[1].add(BigDecimal.ONE);
    }

    public StatsDtos.RepairStatistics repairStatistics(LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().withDayOfMonth(1) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        List<RepairOrder> orders = repairOrderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .ge(RepairOrder::getCreatedAt, from.atStartOfDay())
                .le(RepairOrder::getCreatedAt, to.atTime(23, 59, 59)));
        long total = orders.size();
        long urgent = orders.stream().filter(o -> "URGENT".equals(o.getUrgency())).count();
        long completed = orders.stream().filter(o -> RepairStatus.COMPLETED.name().equals(o.getStatus())).count();
        BigDecimal completionRate = total == 0 ? MoneyUtils.zero()
                : BigDecimal.valueOf(completed * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
        BigDecimal avgHours = averageHours(orders.stream().filter(o -> o.getFinishTime() != null).toList());
        LocalDateTime now = LocalDateTime.now();
        long timeout = orders.stream().filter(order -> {
            if (order.getFinishTime() != null || RepairStatus.CANCELLED.name().equals(order.getStatus())) {
                return false;
            }
            long limit = "URGENT".equals(order.getUrgency()) ? 24 : 72;
            return Duration.between(order.getCreatedAt(), now).toHours() > limit;
        }).count();

        Map<String, Long> statusMap = new LinkedHashMap<>();
        Map<String, Long> typeMap = new LinkedHashMap<>();
        Map<String, List<RepairOrder>> assigneeMap = new LinkedHashMap<>();
        for (RepairOrder order : orders) {
            statusMap.merge(order.getStatus(), 1L, Long::sum);
            typeMap.merge(order.getRepairType(), 1L, Long::sum);
            String assignee = StringUtils.hasText(order.getAssigneeName()) ? order.getAssigneeName() : "未派单";
            assigneeMap.computeIfAbsent(assignee, k -> new ArrayList<>()).add(order);
        }

        List<StatsDtos.Distribution> statusRows = statusMap.entrySet().stream()
                .map(entry -> StatsDtos.Distribution.builder()
                        .key(entry.getKey())
                        .label(repairStatusLabel(entry.getKey()))
                        .count(entry.getValue())
                        .build())
                .toList();
        List<StatsDtos.Distribution> typeRows = typeMap.entrySet().stream()
                .map(entry -> StatsDtos.Distribution.builder()
                        .key(entry.getKey()).label(entry.getKey()).count(entry.getValue())
                        .build())
                .toList();
        List<StatsDtos.AssigneeRow> assigneeRows = assigneeMap.entrySet().stream()
                .map(entry -> {
                    List<RepairOrder> list = entry.getValue();
                    long done = list.stream().filter(o -> RepairStatus.COMPLETED.name().equals(o.getStatus())).count();
                    return StatsDtos.AssigneeRow.builder()
                            .assigneeName(entry.getKey())
                            .count(list.size())
                            .completedCount(done)
                            .avgHandleHours(averageHours(list.stream().filter(o -> o.getFinishTime() != null).toList()))
                            .build();
                })
                .sorted(Comparator.comparingLong(StatsDtos.AssigneeRow::getCount).reversed())
                .toList();

        return StatsDtos.RepairStatistics.builder()
                .total(total)
                .urgentCount(urgent)
                .completedCount(completed)
                .completionRate(completionRate)
                .avgHandleHours(avgHours)
                .timeoutCount(timeout)
                .statusRows(statusRows)
                .typeRows(typeRows)
                .assigneeRows(assigneeRows)
                .build();
    }

    private BigDecimal averageHours(List<RepairOrder> orders) {
        if (orders.isEmpty()) {
            return MoneyUtils.zero();
        }
        long minutes = orders.stream()
                .filter(order -> order.getCreatedAt() != null && order.getFinishTime() != null)
                .mapToLong(order -> Duration.between(order.getCreatedAt(), order.getFinishTime()).toMinutes())
                .sum();
        long count = orders.stream()
                .filter(order -> order.getCreatedAt() != null && order.getFinishTime() != null)
                .count();
        if (count == 0) {
            return MoneyUtils.zero();
        }
        return BigDecimal.valueOf(minutes)
                .divide(BigDecimal.valueOf(count * 60L), 2, RoundingMode.HALF_UP);
    }

    public StatsDtos.ReconcileReport reconcile(LocalDate start, LocalDate end) {
        LocalDate from = start == null ? LocalDate.now().withDayOfMonth(1) : start;
        LocalDate to = end == null ? LocalDate.now() : end;
        LocalDateTime fromTime = from.atStartOfDay();
        LocalDateTime toTime = to.atTime(23, 59, 59);

        QueryWrapper<Bill> base = new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name())
                .ge("generated_at", fromTime).le("generated_at", toTime);
        BigDecimal receivable = MoneyUtils.scale(billMapper.sumReceivable(base));
        BigDecimal received = MoneyUtils.scale(billMapper.sumPaid(
                new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name())
                        .ge("generated_at", fromTime).le("generated_at", toTime)));
        BigDecimal discount = MoneyUtils.scale(billMapper.sumDiscount(
                new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name())
                        .ge("generated_at", fromTime).le("generated_at", toTime)));
        BigDecimal lateFee = MoneyUtils.scale(billMapper.sumLateFee(
                new QueryWrapper<Bill>().eq("deleted", 0).ne("status", BillStatus.VOID.name())
                        .ge("generated_at", fromTime).le("generated_at", toTime)));

        QueryWrapper<Payment> onlineWrapper = new QueryWrapper<Payment>().eq("pay_status", "SUCCESS")
                .eq("pay_method", PayMethod.WECHAT.name()).ge("pay_time", fromTime).le("pay_time", toTime);
        QueryWrapper<Payment> cashWrapper = new QueryWrapper<Payment>().eq("pay_status", "SUCCESS")
                .eq("pay_method", PayMethod.CASH.name()).ge("pay_time", fromTime).le("pay_time", toTime);
        QueryWrapper<Payment> otherWrapper = new QueryWrapper<Payment>().eq("pay_status", "SUCCESS")
                .eq("pay_method", PayMethod.OTHER.name()).ge("pay_time", fromTime).le("pay_time", toTime);

        List<Bill> verifiedBills = billMapper.selectList(new LambdaQueryWrapper<Bill>()
                .eq(Bill::getStatus, BillStatus.VERIFIED.name())
                .ge(Bill::getGeneratedAt, fromTime).le(Bill::getGeneratedAt, toTime));
        BigDecimal verified = verifiedBills.stream()
                .map(Bill::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Payment> refundPayments = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .gt(Payment::getRefundedAmount, BigDecimal.ZERO)
                .ge(Payment::getPayTime, fromTime).le(Payment::getPayTime, toTime));
        BigDecimal refund = refundPayments.stream()
                .map(Payment::getRefundedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return StatsDtos.ReconcileReport.builder()
                .startDate(from.toString())
                .endDate(to.toString())
                .receivableAmount(receivable)
                .receivedAmount(received)
                .pendingAmount(MoneyUtils.scale(receivable.subtract(received)))
                .onlineAmount(MoneyUtils.scale(paymentMapper.sumAmount(onlineWrapper)))
                .cashAmount(MoneyUtils.scale(paymentMapper.sumAmount(cashWrapper)))
                .otherAmount(MoneyUtils.scale(paymentMapper.sumAmount(otherWrapper)))
                .refundAmount(MoneyUtils.scale(refund))
                .verifiedAmount(MoneyUtils.scale(verified))
                .discountAmount(discount)
                .lateFeeAmount(lateFee)
                .build();
    }

    private String payMethodLabel(String method) {
        for (PayMethod item : PayMethod.values()) {
            if (item.name().equals(method)) {
                return item.getLabel();
            }
        }
        return method;
    }

    private String repairStatusLabel(String status) {
        for (RepairStatus item : RepairStatus.values()) {
            if (item.name().equals(status)) {
                return item.getLabel();
            }
        }
        return status;
    }

    private String str(Map<String, Object> row, String key) {
        Object value = pick(row, key);
        return value == null ? null : String.valueOf(value);
    }

    private long num(Map<String, Object> row, String key) {
        Object value = pick(row, key);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private BigDecimal dec(Map<String, Object> row, String key) {
        Object value = pick(row, key);
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return value instanceof Number number ? BigDecimal.valueOf(number.doubleValue()) : BigDecimal.ZERO;
    }

    private Object pick(Map<String, Object> row, String key) {
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
