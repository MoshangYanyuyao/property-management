package com.community.property.enums;

import lombok.Getter;

/**
 * 账单状态
 */
@Getter
public enum BillStatus {

    UNPAID("待缴费"),
    PARTIAL("部分缴费"),
    PAID("已缴费"),
    VERIFIED("已核销"),
    REDUCED("已减免"),
    VOID("已作废");

    private final String label;

    BillStatus(String label) {
        this.label = label;
    }

    /** 允许继续缴费的状态 */
    public boolean payable() {
        return this == UNPAID || this == PARTIAL;
    }

    /** 已结清（含核销） */
    public boolean settled() {
        return this == PAID || this == VERIFIED;
    }

    public static String labelOf(String name) {
        for (BillStatus status : values()) {
            if (status.name().equals(name)) {
                return status.label;
            }
        }
        return name;
    }
}
