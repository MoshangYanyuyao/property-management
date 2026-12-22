package com.community.property.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.community.property.dto.BillDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.RepairOrder;
import com.community.property.entity.SysUser;
import com.community.property.enums.BillStatus;
import com.community.property.enums.NoticeType;
import com.community.property.enums.RepairStatus;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.RepairOrderMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.service.BillService;
import com.community.property.service.NoticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * 定时任务：按月自动出账、每日滞纳金计算、工单超时提醒、缴费逾期提醒
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final BillService billService;
    private final NoticeService noticeService;
    private final BillMapper billMapper;
    private final RepairOrderMapper repairOrderMapper;
    private final SysUserMapper userMapper;

    /**
     * 每月 1 日 02:00 自动生成当月账单（重复执行不会产生重复账单）
     */
    @Scheduled(cron = "0 0 2 1 * ?")
    public void monthlyGenerateBills() {
        String period = YearMonth.now().toString();
        BillDtos.GenerateRequest request = new BillDtos.GenerateRequest(period, null, null, null);
        BillDtos.GenerateResult result = billService.generate(request, true, null);
        log.info("定时出账完成 period={} 生成 {} 条，跳过 {} 条", period,
                result.getGeneratedCount(), result.getSkippedCount());
    }

    /**
     * 每日 02:30 计算逾期账单滞纳金
     */
    @Scheduled(cron = "0 30 2 * * ?")
    public void calcLateFee() {
        int updated = billService.applyLateFee();
        log.info("滞纳金计算完成，更新 {} 条账单", updated);
    }

    /**
     * 每 30 分钟扫描超时工单：紧急 24 小时、普通 72 小时未完成则提醒
     */
    @Scheduled(cron = "0 0/30 * * * ?")
    public void repairOrderTimeoutReminder() {
        List<RepairOrder> orders = repairOrderMapper.selectList(new LambdaQueryWrapper<RepairOrder>()
                .notIn(RepairOrder::getStatus, RepairStatus.COMPLETED.name(),
                        RepairStatus.REJECTED.name(), RepairStatus.CANCELLED.name()));
        LocalDateTime now = LocalDateTime.now();
        for (RepairOrder order : orders) {
            long limit = "URGENT".equals(order.getUrgency()) ? 24 : 72;
            if (Duration.between(order.getCreatedAt(), now).toHours() <= limit) {
                continue;
            }
            List<Long> receivers = userMapper.selectUserIdsByRole("SERVICE");
            receivers.addAll(userMapper.selectUserIdsByRole("ADMIN"));
            for (Long receiver : receivers.stream().distinct().toList()) {
                if (noticeService.existsToday(receiver, NoticeType.ORDER_TIMEOUT, order.getId())) {
                    continue;
                }
                noticeService.push(receiver, NoticeType.ORDER_TIMEOUT, "工单超时提醒",
                        String.format("工单 %s 已超过 %d 小时未完成，当前状态：%s，请及时跟进。",
                                order.getOrderNo(), limit,
                                RepairStatus.valueOf(order.getStatus()).getLabel()), order.getId());
            }
        }
    }

    /**
     * 每日 09:00 逾期缴费提醒
     */
    @Scheduled(cron = "0 0 9 * * ?")
    public void paymentOverdueReminder() {
        List<Bill> bills = billMapper.selectList(new LambdaQueryWrapper<Bill>()
                .in(Bill::getStatus, BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt(Bill::getDueDate, LocalDate.now()));
        for (Bill bill : bills) {
            if (bill.getOwnerId() == null) {
                continue;
            }
            SysUser user = userMapper.selectByOwnerId(bill.getOwnerId());
            if (user == null || noticeService.existsToday(user.getId(), NoticeType.PAYMENT_OVERDUE, bill.getId())) {
                continue;
            }
            noticeService.push(user.getId(), NoticeType.PAYMENT_OVERDUE, "缴费逾期提醒",
                    String.format("账单 %s（账期 %s）已逾期，待缴金额 %.2f 元，请尽快缴费。",
                            bill.getBillNo(), bill.getPeriod(),
                            bill.getReceivableAmount().subtract(bill.getPaidAmount()).doubleValue()), bill.getId());
        }
        log.info("逾期缴费提醒完成，涉及 {} 条账单", bills.size());
    }
}
