package com.community.property.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("bill")
public class Bill {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String billNo;

    private Long houseId;

    private Long ownerId;

    private Long feeItemId;

    /** 账期，格式 yyyy-MM */
    private String period;

    private BigDecimal area;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    /** 本金 */
    private BigDecimal principalAmount;

    /** 滞纳金 */
    private BigDecimal lateFee;

    /** 优惠或减免金额 */
    private BigDecimal discountAmount;

    /** 应收金额 */
    private BigDecimal receivableAmount;

    /** 已收金额 */
    private BigDecimal paidAmount;

    /** UNPAID / PARTIAL / PAID / VERIFIED / REDUCED / VOID */
    private String status;

    private LocalDate dueDate;

    /** MANUAL / SCHEDULED / WORK_ORDER */
    private String generateType;

    private Long generatedBy;

    private LocalDateTime generatedAt;

    /** 关联工单（维修费账单） */
    private Long repairOrderId;

    private String remark;

    /** 乐观锁版本号，防止并发重复核销 */
    @Version
    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;

    public BigDecimal pendingAmount() {
        return receivableAmount.subtract(paidAmount).max(BigDecimal.ZERO);
    }
}
