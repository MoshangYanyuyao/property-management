package com.community.property.enums;

import lombok.Getter;

/**
 * 房屋状态
 */
@Getter
public enum HouseStatus {

    OCCUPIED("已入住"),
    VACANT("空置"),
    RENOVATING("装修中");

    private final String label;

    HouseStatus(String label) {
        this.label = label;
    }
}
