package com.community.property.common;

import lombok.Getter;

/**
 * 统一错误码
 */
@Getter
public enum ErrorCode {

    SUCCESS(200, "成功"),
    PARAM_ERROR(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有操作权限"),
    NOT_FOUND(404, "请求的数据不存在"),
    METHOD_NOT_ALLOWED(405, "请求方式不支持"),
    CONFLICT(409, "数据冲突，请刷新后重试"),
    SYSTEM_ERROR(500, "系统繁忙，请稍后再试"),

    LOGIN_FAILED(1001, "用户名或密码错误"),
    ACCOUNT_DISABLED(1002, "账号已被禁用"),
    OLD_PASSWORD_ERROR(1003, "原密码不正确"),

    HOUSE_NOT_FOUND(2001, "房屋不存在"),
    HOUSE_ALREADY_BOUND(2002, "该房屋已被其他业主绑定"),
    OWNER_NOT_FOUND(2003, "业主不存在"),
    BINDING_NOT_FOUND(2004, "业主与房屋的绑定关系不存在"),

    FEE_ITEM_NOT_FOUND(3001, "收费项目不存在"),
    BILL_NOT_FOUND(3002, "账单不存在"),
    BILL_NOT_PAYABLE(3003, "当前账单状态不允许缴费"),
    BILL_DUPLICATED(3004, "同一房屋、同一收费项目、同一账期已存在账单"),
    BILL_ALREADY_PAID(3005, "账单已结清，无需重复缴费"),
    AMOUNT_NOT_MATCH(3006, "缴费金额与待缴金额不一致"),
    BILL_VOIDED(3007, "账单已作废，不能继续操作"),

    PAYMENT_NOT_FOUND(3101, "缴费流水不存在"),
    PAYMENT_ALREADY_PROCESSED(3102, "该笔缴费已处理，请勿重复提交"),
    RECEIPT_NOT_FOUND(3103, "收据不存在"),
    REFUND_AMOUNT_EXCEEDED(3104, "退款金额超过可退金额"),

    REPAIR_ORDER_NOT_FOUND(4001, "工单不存在"),
    ILLEGAL_STATUS_TRANSITION(4002, "工单状态流转不合法"),
    ORDER_NOT_ASSIGNED(4003, "工单尚未派单"),
    NOT_ORDER_ASSIGNEE(4004, "只能操作指派给自己的工单"),
    FEE_ALREADY_CONFIRMED(4005, "工单费用已确认并归集，不能重复确认"),
    WORK_ORDER_BILL_EXISTS(4006, "工单费用已进入账单，不能重复归集"),

    DATA_SCOPE_DENIED(5001, "无权访问该数据");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
