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
@TableName("repair_fee")
public class RepairFee {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private BigDecimal materialFee;

    private BigDecimal laborFee;

    private BigDecimal otherFee;

    private BigDecimal totalFee;

    private String itemDesc;

    private Integer confirmed;

    private Long confirmBy;

    private String confirmName;

    private LocalDateTime confirmAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
