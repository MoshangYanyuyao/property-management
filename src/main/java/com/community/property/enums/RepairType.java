package com.community.property.enums;

import lombok.Getter;

/**
 * 报修类型字典：业主提交工单时选择，编码入库，展示用中文名
 */
@Getter
public enum RepairType {

    WATER_ELECTRIC("水电维修"),
    PIPELINE("管道疏通"),
    DOOR_WINDOW("门窗五金"),
    APPLIANCE("家电设备"),
    ELEVATOR("电梯故障"),
    PUBLIC_AREA("公共区域"),
    CLEANING("卫生保洁"),
    OTHER("其他");

    private final String label;

    RepairType(String label) {
        this.label = label;
    }

    /** 编码转中文名，兼容历史上直接存中文的数据 */
    public static String labelOf(String code) {
        if (code == null || code.isBlank()) {
            return OTHER.label;
        }
        for (RepairType type : values()) {
            if (type.name().equalsIgnoreCase(code) || type.label.equals(code)) {
                return type.label;
            }
        }
        return code;
    }

    /** 前端可能提交编码或中文名，统一规范成编码；无法识别时归入“其他” */
    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return OTHER.name();
        }
        for (RepairType type : values()) {
            if (type.name().equalsIgnoreCase(value) || type.label.equals(value)) {
                return type.name();
            }
        }
        return OTHER.name();
    }
}
