package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业主与房屋绑定关系（解绑不物理删除，保留解绑时间与操作人）
 */
@Data
@TableName("owner_house")
public class OwnerHouse {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ownerId;

    private Long houseId;

    /** OWNER / FAMILY */
    private String relation;

    /** 主要账单归属：1 是，0 否 */
    private Integer primaryFlag;

    /** ACTIVE / UNBOUND */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime bindTime;

    private LocalDateTime unbindTime;

    private Long operatorId;

    private String remark;
}
