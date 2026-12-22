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
@TableName("payment")
public class Payment {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 缴费流水号，全局唯一 */
    private String paymentNo;

    private Long billId;

    private Long houseId;

    private Long ownerId;

    private BigDecimal amount;

    /** WECHAT / CASH / OTHER */
    private String payMethod;

    /** PENDING / SUCCESS / FAILED / REFUNDED / PARTIAL_REFUND */
    private String payStatus;

    private String channel;

    private LocalDateTime callbackTime;

    private String payerName;

    /** 经办人（现金收款时必填） */
    private Long operatorId;

    private LocalDateTime payTime;

    private BigDecimal refundedAmount;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
