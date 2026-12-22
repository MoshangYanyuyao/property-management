package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 工单状态流转记录
 */
@Data
@TableName("repair_order_log")
public class RepairOrderLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private String fromStatus;

    private String toStatus;

    /** SUBMIT / ASSIGN / TRANSFER / ACCEPT / START / FINISH / PASS / REJECT / CANCEL / RETURN / CONFIRM_FEE */
    private String action;

    private Long operatorId;

    private String operatorName;

    private String remark;

    private String images;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
