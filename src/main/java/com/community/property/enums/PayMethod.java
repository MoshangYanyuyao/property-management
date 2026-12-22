package com.community.property.enums;

import lombok.Getter;

/**
 * 收款方式
 */
@Getter
public enum PayMethod {

    WECHAT("微信支付"),
    CASH("现金"),
    OTHER("其他线下方式");

    private final String label;

    PayMethod(String label) {
        this.label = label;
    }
}
