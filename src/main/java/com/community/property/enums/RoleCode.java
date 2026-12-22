package com.community.property.enums;

import lombok.Getter;

/**
 * 角色编码
 */
@Getter
public enum RoleCode {

    ADMIN("系统管理员"),
    FINANCE("物业财务"),
    SERVICE("物业客服"),
    REPAIR("维修人员"),
    OWNER("业主");

    private final String label;

    RoleCode(String label) {
        this.label = label;
    }
}
