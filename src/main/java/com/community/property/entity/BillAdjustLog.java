package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账单调整记录：账单生成后因特殊原因调整金额必须留痕
 */
@Data
@TableName("bill_adjust_log")
public class BillAdjustLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long billId;

    /** DISCOUNT / LATE_FEE / AMOUNT / VOID */
    private String adjustType;

    private BigDecimal beforeAmount;

    private BigDecimal afterAmount;

    private BigDecimal adjustAmount;

    private String reason;

    private Long operatorId;

    private String operatorName;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
