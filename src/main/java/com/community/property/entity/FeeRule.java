package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 计费规则：可按小区/楼栋覆盖收费项目的默认计费方式
 */
@Data
@TableName("fee_rule")
public class FeeRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long feeItemId;

    private Long communityId;

    private Long buildingId;

    private String calcMode;

    private BigDecimal unitPrice;

    private String cycle;

    private String ladderRule;

    private BigDecimal lateFeeRate;

    private LocalDate effectiveDate;

    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
