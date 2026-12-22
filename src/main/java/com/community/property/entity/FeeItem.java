package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("fee_item")
public class FeeItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    /** FIXED / BY_AREA / BY_PARKING / BY_WORK_ORDER / LADDER */
    private String calcMode;

    private BigDecimal unitPrice;

    /** 单位，例如 元/月·户、元/㎡·月 */
    private String unit;

    /** MONTH / QUARTER / YEAR / ONCE */
    private String cycle;

    /** 阶梯规则 JSON，例如 [{"max":90,"price":1.20},{"max":999999,"price":1.50}] */
    private String ladderRule;

    /** 每日滞纳金比例，例如 0.000500 */
    private BigDecimal lateFeeRate;

    private String status;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
