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
@TableName("repair_order")
public class RepairOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 工单号，全局唯一 */
    private String orderNo;

    private Long houseId;

    private Long ownerId;

    /** 报修类型：水电/门窗/电梯/公共设施/其他 */
    private String repairType;

    private String description;

    /** URGENT / NORMAL */
    private String urgency;

    private String contactName;

    private String contactPhone;

    private LocalDateTime expectTime;

    /** 图片地址，多个用英文逗号分隔 */
    private String images;

    /** 见 RepairStatus */
    private String status;

    private Long assigneeId;

    private String assigneeName;

    private String dispatchRemark;

    private String rejectReason;

    private LocalDateTime finishTime;

    private BigDecimal totalFee;

    /** 费用是否已确认并归集到账单：1 是，0 否 */
    private Integer feeConfirmed;

    private Long billId;

    private Integer rating;

    private String acceptComment;

    /** MINI / WEB */
    private String source;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
