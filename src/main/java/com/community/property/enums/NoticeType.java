package com.community.property.enums;

import lombok.Getter;

/**
 * 站内通知类型
 */
@Getter
public enum NoticeType {

    ORDER_SUBMITTED("工单提交成功"),
    ORDER_ASSIGNED("工单已派单"),
    ORDER_ACCEPTED("维修人员接单"),
    ORDER_PENDING_ACCEPT("工单待验收"),
    ORDER_COMPLETED("工单验收完成"),
    ORDER_TIMEOUT("工单超时提醒"),
    URGENT_ORDER("紧急工单通知"),
    BILL_GENERATED("账单生成"),
    PAYMENT_SUCCESS("缴费成功"),
    RECEIPT_GENERATED("收据生成"),
    PAYMENT_OVERDUE("缴费逾期提醒");

    private final String label;

    NoticeType(String label) {
        this.label = label;
    }
}
