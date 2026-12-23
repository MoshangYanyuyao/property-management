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

/**
 * 车位（一户一车位）
 */
@Data
@TableName("parking_space")
public class ParkingSpace {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long communityId;

    /** 绑定房屋，一个房屋最多一个车位 */
    private Long houseId;

    /** 业主，随房屋绑定关系带出，可为空 */
    private Long ownerId;

    private String spaceNo;

    /** FIXED 固定车位 / TEMP 临停 / UNDERGROUND 地下 / GROUND 地面 */
    private String parkingType;

    private BigDecimal monthlyFee;

    /** IN_USE 使用中 / IDLE 空闲 / LOCKED 锁定 */
    private String status;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
