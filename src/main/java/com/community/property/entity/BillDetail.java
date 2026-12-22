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
@TableName("bill_detail")
public class BillDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long billId;

    private Long feeItemId;

    private String itemName;

    /** FEE_ITEM / WORK_ORDER / ADJUST */
    private String sourceType;

    /** 来源单据ID，例如工单ID */
    private Long sourceId;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    private BigDecimal amount;

    private String calcDesc;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
