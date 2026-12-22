package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("receipt")
public class Receipt {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 收据编号，全局唯一 */
    private String receiptNo;

    private String paymentNo;

    private Long billId;

    private String ownerName;

    private String houseNo;

    private String feeItemName;

    private String period;

    private BigDecimal amount;

    /** 金额大写 */
    private String amountCn;

    private String payMethod;

    private String payee;

    private LocalDateTime payTime;

    private Integer printCount;

    private LocalDateTime lastPrintAt;

    private Long lastPrintBy;

    private String lastPrintName;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
