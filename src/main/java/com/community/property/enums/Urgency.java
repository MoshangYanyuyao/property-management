package com.community.property.enums;

import lombok.Getter;

/**
 * 工单紧急程度
 */
@Getter
public enum Urgency {

    URGENT("紧急"),
    NORMAL("普通");

    private final String label;

    Urgency(String label) {
        this.label = label;
    }
}
