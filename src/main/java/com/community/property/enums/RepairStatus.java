package com.community.property.enums;

import lombok.Getter;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 工单状态机：待受理 → 已派单 → 已接单 → 处理中 → 待验收 → 已完成
 * 同时支持驳回、取消、转派、退回、验收不通过后重新处理
 */
@Getter
public enum RepairStatus {

    PENDING("待受理"),
    ASSIGNED("已派单"),
    ACCEPTED("已接单"),
    PROCESSING("处理中"),
    PENDING_ACCEPT("待验收"),
    COMPLETED("已完成"),
    REJECTED("已驳回"),
    CANCELLED("已取消");

    private final String label;

    RepairStatus(String label) {
        this.label = label;
    }

    private static final Map<RepairStatus, Set<RepairStatus>> TRANSITIONS = Map.of(
            PENDING, EnumSet.of(ASSIGNED, REJECTED, CANCELLED),
            ASSIGNED, EnumSet.of(ACCEPTED, PENDING, ASSIGNED, CANCELLED),
            ACCEPTED, EnumSet.of(PROCESSING, ASSIGNED, CANCELLED),
            PROCESSING, EnumSet.of(PENDING_ACCEPT, ASSIGNED, CANCELLED),
            PENDING_ACCEPT, EnumSet.of(COMPLETED, PROCESSING),
            COMPLETED, EnumSet.noneOf(RepairStatus.class),
            REJECTED, EnumSet.noneOf(RepairStatus.class),
            CANCELLED, EnumSet.noneOf(RepairStatus.class)
    );

    /** 校验状态流转是否合法 */
    public boolean canTransitTo(RepairStatus target) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public boolean finished() {
        return this == COMPLETED || this == REJECTED || this == CANCELLED;
    }
}
