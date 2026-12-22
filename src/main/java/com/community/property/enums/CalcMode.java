package com.community.property.enums;

import lombok.Getter;

/**
 * 计费方式
 */
@Getter
public enum CalcMode {

    FIXED("固定金额"),
    BY_AREA("按建筑面积"),
    BY_PARKING("按车位计费"),
    BY_WORK_ORDER("按工单实际费用"),
    LADDER("阶梯计费");

    private final String label;

    CalcMode(String label) {
        this.label = label;
    }
}
