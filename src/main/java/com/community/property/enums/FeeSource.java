package com.community.property.enums;

import lombok.Getter;

/**
 * 费用来源：收费项目、维修工单、账单调整
 */
@Getter
public enum FeeSource {

    FEE_ITEM("收费项目"),
    WORK_ORDER("维修工单"),
    ADJUST("账单调整");

    private final String label;

    FeeSource(String label) {
        this.label = label;
    }
}
