package com.community.property.enums;

import lombok.Getter;

/**
 * 缴费流水状态
 */
@Getter
public enum PayStatus {

    PENDING("待支付"),
    SUCCESS("支付成功"),
    FAILED("支付失败"),
    REFUNDED("已退款"),
    PARTIAL_REFUND("部分退款");

    private final String label;

    PayStatus(String label) {
        this.label = label;
    }
}
