package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.RepairDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.Community;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.RepairAttachment;
import com.community.property.entity.RepairFee;
import com.community.property.entity.RepairOrder;
import com.community.property.entity.RepairOrderLog;
import com.community.property.entity.SysUser;
import com.community.property.enums.NoticeType;
import com.community.property.enums.RepairStatus;
import com.community.property.enums.RepairType;
import com.community.property.enums.RoleCode;
import com.community.property.enums.Urgency;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.CommunityMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.RepairAttachmentMapper;
import com.community.property.mapper.RepairFeeMapper;
import com.community.property.mapper.RepairOrderLogMapper;
import com.community.property.mapper.RepairOrderMapper;
import com.community.property.mapper.SysRoleMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import com.community.property.util.BizNoGenerator;
import com.community.property.util.MaskUtils;
import com.community.property.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 报修工单：受理、派单、接单、处理、完工、验收、费用归集，后端严格校验状态流转与数据归属
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RepairOrderService {

    private final RepairOrderMapper orderMapper;
    private final RepairOrderLogMapper logMapper;
    private final RepairFeeMapper feeMapper;
    private final RepairAttachmentMapper attachmentMapper;
    private final HouseMapper houseMapper;
    private final CommunityMapper communityMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final BillMapper billMapper;
    private final BillService billService;
    private final NoticeService noticeService;

    // ------------------------------------------------------------------ 创建与查询

    @Transactional
    public RepairDtos.RepairOrderView create(RepairDtos.CreateRequest request) {
        House house = houseMapper.selectById(request.houseId());
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        Long ownerId;
        if (loginUser.hasRole(RoleCode.OWNER.name()) && loginUser.getOwnerId() != null) {
            if (ownerHouseMapper.countActiveBinding(house.getId(), loginUser.getOwnerId()) == 0) {
                throw new BusinessException(ErrorCode.DATA_SCOPE_DENIED, "只能为本人名下房屋提交报修");
            }
            ownerId = loginUser.getOwnerId();
        } else {
            ownerId = billService.resolvePrimaryOwner(house.getId());
        }
        String urgency = StringUtils.hasText(request.urgency()) ? request.urgency() : Urgency.NORMAL.name();
        if (!Urgency.NORMAL.name().equals(urgency) && !Urgency.URGENT.name().equals(urgency)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "紧急程度取值不合法");
        }

        RepairOrder order = new RepairOrder();
        order.setOrderNo(BizNoGenerator.repairOrderNo(LocalDateTime.now()));
        order.setHouseId(house.getId());
        order.setOwnerId(ownerId);
        order.setRepairType(RepairType.normalize(request.repairType()));
        order.setDescription(request.description());
        order.setUrgency(urgency);
        order.setContactName(StringUtils.hasText(request.contactName()) ? request.contactName()
                : (ownerId == null ? null : ownerName(ownerId)));
        order.setContactPhone(request.contactPhone());
        order.setExpectTime(request.expectTime());
        order.setImages(joinImages(request.images()));
        order.setStatus(RepairStatus.PENDING.name());
        order.setTotalFee(MoneyUtils.zero());
        order.setFeeConfirmed(0);
        order.setSource(loginUser.hasRole(RoleCode.OWNER.name()) ? "MINI" : "WEB");
        orderMapper.insert(order);

        saveAttachments(order.getId(), request.images(), loginUser.getId());
        writeLog(order, null, RepairStatus.PENDING, "SUBMIT", loginUser, "提交报修", request.images());

        SysUser ownerUser = ownerId == null ? null : userMapper.selectByOwnerId(ownerId);
        if (ownerUser != null) {
            noticeService.push(ownerUser.getId(), NoticeType.ORDER_SUBMITTED, "报修提交成功",
                    "工单 " + order.getOrderNo() + " 已提交，物业会尽快受理。", order.getId());
        }
        List<Long> serviceUsers = userMapper.selectUserIdsByRole(RoleCode.SERVICE.name());
        noticeService.pushAll(serviceUsers, NoticeType.ORDER_SUBMITTED, "新报修待受理",
                String.format("房屋 %s 提交%s报修：%s", house.getHouseNo(),
                        Urgency.URGENT.name().equals(urgency) ? "紧急" : "普通", request.description()), order.getId());
        if (Urgency.URGENT.name().equals(urgency)) {
            noticeService.pushAll(userMapper.selectUserIdsByRole(RoleCode.ADMIN.name()),
                    NoticeType.URGENT_ORDER, "紧急工单提醒",
                    "房屋 " + house.getHouseNo() + " 提交紧急报修：" + request.description(), order.getId());
        }
        return detail(order.getId());
    }

    public PageResult<RepairDtos.RepairOrderView> page(String status, String urgency, String repairType,
                                                       Long assigneeId, Long houseId, String keyword,
                                                       LocalDate start, LocalDate end, long page, long size) {
        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<RepairOrder>()
                .eq(StringUtils.hasText(status), RepairOrder::getStatus, status)
                .eq(StringUtils.hasText(urgency), RepairOrder::getUrgency, urgency)
                .eq(StringUtils.hasText(repairType), RepairOrder::getRepairType, RepairType.normalize(repairType))
                .eq(assigneeId != null, RepairOrder::getAssigneeId, assigneeId)
                .eq(houseId != null, RepairOrder::getHouseId, houseId)
                .and(StringUtils.hasText(keyword), w -> w.like(RepairOrder::getOrderNo, keyword)
                        .or().like(RepairOrder::getDescription, keyword)
                        .or().like(RepairOrder::getContactPhone, keyword))
                .ge(start != null, RepairOrder::getCreatedAt, start == null ? null : start.atStartOfDay())
                .le(end != null, RepairOrder::getCreatedAt, end == null ? null : end.atTime(23, 59, 59))
                .orderByDesc(RepairOrder::getId);
        applyDataScope(wrapper);
        Page<RepairOrder> result = orderMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                toViews(result.getRecords(), false));
    }

    /**
     * 数据权限：业主仅本人房屋，维修人员仅指派给自己的工单
     */
    private void applyDataScope(LambdaQueryWrapper<RepairOrder> wrapper) {
        LoginUser loginUser = SecurityUtils.currentUser();
        boolean isOwner = loginUser.hasRole(RoleCode.OWNER.name())
                && !loginUser.hasRole(RoleCode.ADMIN.name())
                && !loginUser.hasRole(RoleCode.FINANCE.name())
                && !loginUser.hasRole(RoleCode.SERVICE.name());
        if (isOwner) {
            wrapper.eq(RepairOrder::getOwnerId, loginUser.getOwnerId());
            return;
        }
        boolean onlyAssignee = loginUser.hasRole(RoleCode.REPAIR.name())
                && !loginUser.hasRole(RoleCode.ADMIN.name())
                && !loginUser.hasRole(RoleCode.SERVICE.name())
                && !loginUser.hasRole(RoleCode.FINANCE.name());
        if (onlyAssignee) {
            wrapper.eq(RepairOrder::getAssigneeId, loginUser.getId());
        }
    }

    public RepairDtos.RepairOrderView detail(Long id) {
        RepairOrder order = requireOrder(id);
        checkScope(order);
        return toViews(List.of(order), true).get(0);
    }

    private RepairOrder requireOrder(Long id) {
        RepairOrder order = orderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ErrorCode.REPAIR_ORDER_NOT_FOUND);
        }
        return order;
    }

    private void checkScope(RepairOrder order) {
        LoginUser loginUser = SecurityUtils.currentUser();
        if (loginUser.hasRole(RoleCode.OWNER.name()) && !isStaff(loginUser)) {
            if (order.getOwnerId() != null && !order.getOwnerId().equals(loginUser.getOwnerId())
                    && ownerHouseMapper.countActiveBinding(order.getHouseId(), loginUser.getOwnerId()) == 0) {
                throw new BusinessException(ErrorCode.DATA_SCOPE_DENIED);
            }
            return;
        }
        if (loginUser.hasRole(RoleCode.REPAIR.name()) && !isStaff(loginUser)) {
            if (order.getAssigneeId() == null || !order.getAssigneeId().equals(loginUser.getId())) {
                throw new BusinessException(ErrorCode.NOT_ORDER_ASSIGNEE);
            }
        }
    }

    private boolean isStaff(LoginUser loginUser) {
        return loginUser.hasRole(RoleCode.ADMIN.name()) || loginUser.hasRole(RoleCode.SERVICE.name())
                || loginUser.hasRole(RoleCode.FINANCE.name());
    }

    private List<RepairDtos.RepairOrderView> toViews(List<RepairOrder> orders, boolean withDetail) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, String> communities = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        Map<Long, Owner> owners = ownerMapper.selectList(null).stream()
                .collect(Collectors.toMap(Owner::getId, Function.identity()));
        List<Long> billIds = orders.stream().map(RepairOrder::getBillId).filter(Objects::nonNull).toList();
        Map<Long, Bill> bills = billIds.isEmpty() ? Map.of()
                : billMapper.selectList(new LambdaQueryWrapper<Bill>().in(Bill::getId, billIds))
                .stream().collect(Collectors.toMap(Bill::getId, Function.identity()));
        List<Long> orderIds = orders.stream().map(RepairOrder::getId).toList();
        Map<Long, List<RepairOrderLog>> logs = withDetail
                ? logMapper.selectList(new LambdaQueryWrapper<RepairOrderLog>()
                        .in(RepairOrderLog::getOrderId, orderIds).orderByAsc(RepairOrderLog::getId))
                .stream().collect(Collectors.groupingBy(RepairOrderLog::getOrderId))
                : Map.of();
        Map<Long, List<RepairAttachment>> attachments = withDetail
                ? attachmentMapper.selectList(new LambdaQueryWrapper<RepairAttachment>()
                        .in(RepairAttachment::getOrderId, orderIds).orderByAsc(RepairAttachment::getId))
                .stream().collect(Collectors.groupingBy(RepairAttachment::getOrderId))
                : Map.of();
        Map<Long, RepairFee> fees = withDetail
                ? feeMapper.selectList(new LambdaQueryWrapper<RepairFee>()
                        .in(RepairFee::getOrderId, orderIds).orderByDesc(RepairFee::getId))
                .stream().collect(Collectors.toMap(RepairFee::getOrderId, Function.identity(), (a, b) -> a))
                : Map.of();

        return orders.stream().map(order -> {
            House house = houses.get(order.getHouseId());
            Owner owner = order.getOwnerId() == null ? null : owners.get(order.getOwnerId());
            Bill bill = order.getBillId() == null ? null : bills.get(order.getBillId());
            RepairDtos.RepairOrderView view = RepairDtos.RepairOrderView.builder()
                    .id(order.getId())
                    .orderNo(order.getOrderNo())
                    .houseId(order.getHouseId())
                    .houseNo(house == null ? null : house.getHouseNo())
                    .communityName(house == null ? null : communities.get(house.getCommunityId()))
                    .ownerId(order.getOwnerId())
                    .ownerName(owner == null ? null : owner.getName())
                    .maskedPhone(owner == null ? null : MaskUtils.maskPhone(owner.getPhone()))
                    .repairType(order.getRepairType())
                    .repairTypeLabel(RepairType.labelOf(order.getRepairType()))
                    .description(order.getDescription())
                    .urgency(order.getUrgency())
                    .urgencyLabel(urgencyLabel(order.getUrgency()))
                    .status(order.getStatus())
                    .statusLabel(statusLabel(order.getStatus()))
                    .assigneeId(order.getAssigneeId())
                    .assigneeName(order.getAssigneeName())
                    .contactName(order.getContactName())
                    .contactPhone(order.getContactPhone())
                    .expectTime(order.getExpectTime())
                    .images(splitImages(order.getImages()))
                    .dispatchRemark(order.getDispatchRemark())
                    .rejectReason(order.getRejectReason())
                    .createdAt(order.getCreatedAt())
                    .finishTime(order.getFinishTime())
                    .totalFee(order.getTotalFee())
                    .feeConfirmed(order.getFeeConfirmed())
                    .billId(order.getBillId())
                    .billNo(bill == null ? null : bill.getBillNo())
                    .billStatus(bill == null ? null : bill.getStatus())
                    .rating(order.getRating())
                    .acceptComment(order.getAcceptComment())
                    .source(order.getSource())
                    .build();
            if (withDetail) {
                view.setLogs(logs.getOrDefault(order.getId(), List.of()).stream()
                        .map(item -> RepairDtos.RepairLogView.builder()
                                .id(item.getId())
                                .action(item.getAction())
                                .actionLabel(actionLabel(item.getAction()))
                                .fromStatus(item.getFromStatus())
                                .fromStatusLabel(item.getFromStatus() == null ? null : statusLabel(item.getFromStatus()))
                                .toStatus(item.getToStatus())
                                .toStatusLabel(item.getToStatus() == null ? null : statusLabel(item.getToStatus()))
                                .operatorId(item.getOperatorId())
                                .operatorName(item.getOperatorName())
                                .remark(item.getRemark())
                                .images(splitImages(item.getImages()))
                                .createdAt(item.getCreatedAt())
                                .build())
                        .toList());
                RepairFee fee = fees.get(order.getId());
                if (fee != null) {
                    view.setFee(RepairDtos.RepairFeeView.builder()
                            .materialFee(fee.getMaterialFee())
                            .laborFee(fee.getLaborFee())
                            .otherFee(fee.getOtherFee())
                            .totalFee(fee.getTotalFee())
                            .itemDesc(fee.getItemDesc())
                            .confirmed(fee.getConfirmed())
                            .confirmName(fee.getConfirmName())
                            .confirmAt(fee.getConfirmAt())
                            .build());
                }
                view.setAttachments(attachments.getOrDefault(order.getId(), List.of()).stream()
                        .map(item -> RepairDtos.AttachmentView.builder()
                                .id(item.getId()).fileUrl(item.getFileUrl()).fileType(item.getFileType()).build())
                        .toList());
                LoginUser loginUser = SecurityUtils.currentUserOrNull();
                view.setCanAccept(RepairStatus.PENDING_ACCEPT.name().equals(order.getStatus())
                        && loginUser != null && loginUser.hasRole(RoleCode.OWNER.name())
                        && order.getOwnerId() != null && order.getOwnerId().equals(loginUser.getOwnerId()));
            }
            return view;
        }).toList();
    }

    // ------------------------------------------------------------------ 派单与状态流转

    @Transactional
    public RepairDtos.RepairOrderView assign(Long id, RepairDtos.AssignRequest request) {
        RepairOrder order = requireOrder(id);
        RepairStatus current = RepairStatus.valueOf(order.getStatus());
        if (current.finished()) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION, "已结束的工单不能派单");
        }
        SysUser worker = validateWorker(request.assigneeId());
        String action = RepairStatus.PENDING.name().equals(order.getStatus()) ? "ASSIGN" : "TRANSFER";
        order.setAssigneeId(worker.getId());
        order.setAssigneeName(worker.getRealName());
        order.setDispatchRemark(request.dispatchRemark());
        order.setStatus(RepairStatus.ASSIGNED.name());
        orderMapper.updateById(order);

        LoginUser loginUser = SecurityUtils.currentUser();
        writeLog(order, current, RepairStatus.ASSIGNED, action, loginUser,
                StringUtils.hasText(request.dispatchRemark()) ? request.dispatchRemark() : "派单给 " + worker.getRealName(), null);
        noticeService.push(worker.getId(), NoticeType.ORDER_ASSIGNED, "新工单派单提醒",
                "工单 " + order.getOrderNo() + " 已派单给您，请及时接单。", order.getId());
        notifyOwner(order, NoticeType.ORDER_ASSIGNED, "工单已派单",
                "工单 " + order.getOrderNo() + " 已派单给 " + worker.getRealName() + "，请留意上门时间。");
        return detail(id);
    }

    @Transactional
    public RepairDtos.RepairOrderView changeStatus(Long id, RepairDtos.StatusRequest request) {
        RepairOrder order = requireOrder(id);
        RepairStatus current = RepairStatus.valueOf(order.getStatus());
        RepairStatus target;
        try {
            target = RepairStatus.valueOf(request.status());
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "目标状态不合法");
        }
        if (!current.canTransitTo(target)) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION,
                    "不允许从「" + current.getLabel() + "」变更为「" + target.getLabel() + "」");
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        boolean staff = isStaff(loginUser);
        boolean assignee = order.getAssigneeId() != null && order.getAssigneeId().equals(loginUser.getId());

        if ((target == RepairStatus.ACCEPTED || target == RepairStatus.PROCESSING) && !staff) {
            if (!assignee) {
                throw new BusinessException(ErrorCode.NOT_ORDER_ASSIGNEE);
            }
        }
        if (target == RepairStatus.CANCELLED && !staff
                && !(loginUser.hasRole(RoleCode.OWNER.name())
                && order.getOwnerId() != null && order.getOwnerId().equals(loginUser.getOwnerId()))) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if ((target == RepairStatus.REJECTED || target == RepairStatus.PENDING) && !staff) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        String action;
        switch (target) {
            case ASSIGNED -> {
                if (request.assigneeId() == null) {
                    throw new BusinessException(ErrorCode.PARAM_ERROR, "转派必须指定维修人员");
                }
                SysUser worker = validateWorker(request.assigneeId());
                order.setAssigneeId(worker.getId());
                order.setAssigneeName(worker.getRealName());
                action = "TRANSFER";
                noticeService.push(worker.getId(), NoticeType.ORDER_ASSIGNED, "工单转派提醒",
                        "工单 " + order.getOrderNo() + " 已转派给您，请及时接单。", order.getId());
            }
            case ACCEPTED -> action = "ACCEPT";
            case PROCESSING -> action = "START";
            case PENDING -> action = "RETURN";
            case REJECTED -> {
                action = "REJECT";
                order.setRejectReason(request.remark());
            }
            case CANCELLED -> action = "CANCEL";
            default -> throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION, "不支持的状态操作");
        }

        order.setStatus(target.name());
        orderMapper.updateById(order);
        writeLog(order, current, target, action, loginUser, request.remark(), null);

        if (target == RepairStatus.CANCELLED || target == RepairStatus.REJECTED) {
            notifyOwner(order, NoticeType.ORDER_COMPLETED,
                    target == RepairStatus.CANCELLED ? "工单已取消" : "工单已驳回",
                    "工单 " + order.getOrderNo() + " 状态更新为「" + target.getLabel() + "」。"
                            + (StringUtils.hasText(request.remark()) ? "说明：" + request.remark() : ""));
        } else {
            notifyOwner(order, NoticeType.ORDER_ACCEPTED, "工单状态更新",
                    "工单 " + order.getOrderNo() + " 状态更新为「" + target.getLabel() + "」。");
        }
        return detail(id);
    }

    private SysUser validateWorker(Long assigneeId) {
        SysUser worker = userMapper.selectById(assigneeId);
        if (worker == null || !"ACTIVE".equals(worker.getStatus())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "维修人员不存在或已停用");
        }
        if (!roleMapper.selectRoleCodesByUserId(worker.getId()).contains(RoleCode.REPAIR.name())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该账号不是维修人员");
        }
        return worker;
    }

    // ------------------------------------------------------------------ 完工、验收与费用归集

    @Transactional
    public RepairDtos.RepairOrderView finish(Long id, RepairDtos.FinishRequest request) {
        RepairOrder order = requireOrder(id);
        RepairStatus current = RepairStatus.valueOf(order.getStatus());
        if (current != RepairStatus.ACCEPTED && current != RepairStatus.PROCESSING) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION, "只有已接单或处理中的工单可以提交完工");
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        if (!isStaff(loginUser) && (order.getAssigneeId() == null || !order.getAssigneeId().equals(loginUser.getId()))) {
            throw new BusinessException(ErrorCode.NOT_ORDER_ASSIGNEE);
        }
        BigDecimal material = MoneyUtils.scale(request.materialFee());
        BigDecimal labor = MoneyUtils.scale(request.laborFee());
        BigDecimal other = MoneyUtils.scale(request.otherFee());
        if (material.signum() < 0 || labor.signum() < 0 || other.signum() < 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "费用不能为负数");
        }
        BigDecimal total = MoneyUtils.scale(material.add(labor).add(other));
        RepairFee existing = feeMapper.selectOne(new LambdaQueryWrapper<RepairFee>()
                .eq(RepairFee::getOrderId, id).orderByDesc(RepairFee::getId).last("LIMIT 1"));
        if (existing != null && Integer.valueOf(1).equals(existing.getConfirmed())) {
            throw new BusinessException(ErrorCode.FEE_ALREADY_CONFIRMED);
        }
        RepairFee fee = existing == null ? new RepairFee() : existing;
        fee.setOrderId(id);
        fee.setMaterialFee(material);
        fee.setLaborFee(labor);
        fee.setOtherFee(other);
        fee.setTotalFee(total);
        fee.setItemDesc(request.itemDesc());
        fee.setConfirmed(0);
        if (fee.getId() == null) {
            feeMapper.insert(fee);
        } else {
            feeMapper.updateById(fee);
        }

        order.setStatus(RepairStatus.PENDING_ACCEPT.name());
        order.setFinishTime(LocalDateTime.now());
        order.setTotalFee(total);
        orderMapper.updateById(order);
        saveAttachments(id, request.images(), loginUser.getId());
        writeLog(order, current, RepairStatus.PENDING_ACCEPT, "FINISH", loginUser,
                StringUtils.hasText(request.remark()) ? request.remark() : "维修完成，等待业主验收", request.images());
        notifyOwner(order, NoticeType.ORDER_PENDING_ACCEPT, "工单待验收",
                String.format("工单 %s 已维修完成，本次费用 %.2f 元，请及时验收。", order.getOrderNo(), total.doubleValue()));
        return detail(id);
    }

    @Transactional
    public RepairDtos.RepairOrderView accept(Long id, RepairDtos.AcceptRequest request) {
        RepairOrder order = requireOrder(id);
        if (!RepairStatus.PENDING_ACCEPT.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION, "只有待验收的工单可以验收");
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        boolean ownerSelf = loginUser.hasRole(RoleCode.OWNER.name())
                && order.getOwnerId() != null && order.getOwnerId().equals(loginUser.getOwnerId());
        if (!ownerSelf && !isStaff(loginUser)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只有业主本人可以验收工单");
        }
        RepairStatus current = RepairStatus.valueOf(order.getStatus());
        RepairStatus target = Boolean.TRUE.equals(request.accepted()) ? RepairStatus.COMPLETED : RepairStatus.PROCESSING;
        if (!current.canTransitTo(target)) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION);
        }
        order.setStatus(target.name());
        order.setRating(request.rating());
        order.setAcceptComment(request.comment());
        orderMapper.updateById(order);
        writeLog(order, current, target, target == RepairStatus.COMPLETED ? "PASS" : "REJECT_ACCEPT",
                loginUser, request.comment(), null);

        if (target == RepairStatus.COMPLETED) {
            if (order.getAssigneeId() != null) {
                noticeService.push(order.getAssigneeId(), NoticeType.ORDER_COMPLETED, "工单验收通过",
                        "工单 " + order.getOrderNo() + " 已通过业主验收。", order.getId());
            }
            notifyOwner(order, NoticeType.ORDER_COMPLETED, "工单已完成",
                    "工单 " + order.getOrderNo() + " 已完成，感谢您的配合。");
        } else {
            if (order.getAssigneeId() != null) {
                noticeService.push(order.getAssigneeId(), NoticeType.ORDER_PENDING_ACCEPT, "验收不通过，请重新处理",
                        "工单 " + order.getOrderNo() + " 验收不通过：" +
                                (StringUtils.hasText(request.comment()) ? request.comment() : "请重新处理"), order.getId());
            }
        }
        return detail(id);
    }

    /**
     * 财务确认工单费用并归集到账单：幂等 + 事务 + 双向关联
     */
    @Transactional
    public RepairDtos.RepairOrderView confirmFee(Long id, RepairDtos.FeeConfirmRequest request) {
        RepairOrder order = requireOrder(id);
        if (!RepairStatus.COMPLETED.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ILLEGAL_STATUS_TRANSITION, "只有已完成的工单可以确认费用");
        }
        if (order.getBillId() != null || Integer.valueOf(1).equals(order.getFeeConfirmed())) {
            throw new BusinessException(ErrorCode.WORK_ORDER_BILL_EXISTS);
        }
        RepairFee fee = feeMapper.selectOne(new LambdaQueryWrapper<RepairFee>()
                .eq(RepairFee::getOrderId, id).orderByDesc(RepairFee::getId).last("LIMIT 1"));
        if (fee == null || fee.getTotalFee() == null || fee.getTotalFee().signum() <= 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该工单没有可归集的费用");
        }
        if (Integer.valueOf(1).equals(fee.getConfirmed())) {
            throw new BusinessException(ErrorCode.FEE_ALREADY_CONFIRMED);
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        Bill bill = billService.appendWorkOrderFee(order, fee, loginUser.getId());

        fee.setConfirmed(1);
        fee.setConfirmBy(loginUser.getId());
        fee.setConfirmName(loginUser.getRealName());
        fee.setConfirmAt(LocalDateTime.now());
        feeMapper.updateById(fee);

        order.setFeeConfirmed(1);
        order.setBillId(bill.getId());
        orderMapper.updateById(order);
        writeLog(order, RepairStatus.COMPLETED, RepairStatus.COMPLETED, "CONFIRM_FEE", loginUser,
                "费用确认并归集到账单 " + bill.getBillNo()
                        + (StringUtils.hasText(request.remark()) ? "，" + request.remark() : ""), null);
        return detail(id);
    }

    public List<RepairDtos.WorkerView> workers() {
        List<Long> workerIds = userMapper.selectUserIdsByRole(RoleCode.REPAIR.name());
        if (workerIds.isEmpty()) {
            return List.of();
        }
        return userMapper.selectList(new LambdaQueryWrapper<SysUser>().in(SysUser::getId, workerIds)).stream()
                .map(user -> RepairDtos.WorkerView.builder()
                        .id(user.getId())
                        .name(user.getRealName())
                        .phone(user.getPhone())
                        .externalFlag(user.getExternalFlag())
                        .remark(user.getRemark())
                        .build())
                .toList();
    }

    /**
     * 待确认费用的工单（工单费用管理页）
     */
    public PageResult<RepairDtos.RepairOrderView> pagePendingFees(String keyword, long page, long size) {
        LambdaQueryWrapper<RepairOrder> wrapper = new LambdaQueryWrapper<RepairOrder>()
                .gt(RepairOrder::getTotalFee, BigDecimal.ZERO)
                .eq(RepairOrder::getFeeConfirmed, 0)
                .in(RepairOrder::getStatus, RepairStatus.PENDING_ACCEPT.name(), RepairStatus.COMPLETED.name())
                .and(StringUtils.hasText(keyword), w -> w.like(RepairOrder::getOrderNo, keyword)
                        .or().like(RepairOrder::getDescription, keyword))
                .orderByDesc(RepairOrder::getFinishTime);
        Page<RepairOrder> result = orderMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                toViews(result.getRecords(), true));
    }

    // ------------------------------------------------------------------ 内部方法

    private void writeLog(RepairOrder order, RepairStatus from, RepairStatus to, String action,
                          LoginUser operator, String remark, List<String> images) {
        RepairOrderLog entity = new RepairOrderLog();
        entity.setOrderId(order.getId());
        entity.setFromStatus(from == null ? null : from.name());
        entity.setToStatus(to == null ? null : to.name());
        entity.setAction(action);
        entity.setOperatorId(operator == null ? null : operator.getId());
        entity.setOperatorName(operator == null ? "系统" : operator.getRealName());
        entity.setRemark(remark);
        entity.setImages(joinImages(images));
        logMapper.insert(entity);
    }

    private void notifyOwner(RepairOrder order, NoticeType type, String title, String content) {
        if (order.getOwnerId() == null) {
            return;
        }
        SysUser ownerUser = userMapper.selectByOwnerId(order.getOwnerId());
        if (ownerUser != null) {
            noticeService.push(ownerUser.getId(), type, title, content, order.getId());
        }
    }

    private void saveAttachments(Long orderId, List<String> images, Long uploaderId) {
        if (images == null || images.isEmpty()) {
            return;
        }
        for (String url : images) {
            if (!StringUtils.hasText(url)) {
                continue;
            }
            RepairAttachment attachment = new RepairAttachment();
            attachment.setOrderId(orderId);
            attachment.setFileUrl(url);
            attachment.setFileType(url.matches(".*\\.(mp4|mov|avi)$") ? "VIDEO" : "IMAGE");
            attachment.setUploaderId(uploaderId);
            attachmentMapper.insert(attachment);
        }
    }

    private String joinImages(List<String> images) {
        return images == null || images.isEmpty() ? null
                : images.stream().filter(StringUtils::hasText).collect(Collectors.joining(","));
    }

    private List<String> splitImages(String images) {
        if (!StringUtils.hasText(images)) {
            return new ArrayList<>();
        }
        return Arrays.stream(images.split(",")).filter(StringUtils::hasText).toList();
    }

    private String statusLabel(String status) {
        for (RepairStatus item : RepairStatus.values()) {
            if (item.name().equals(status)) {
                return item.getLabel();
            }
        }
        return status;
    }

    private String urgencyLabel(String urgency) {
        for (Urgency item : Urgency.values()) {
            if (item.name().equals(urgency)) {
                return item.getLabel();
            }
        }
        return urgency;
    }

    private String actionLabel(String action) {
        return switch (action) {
            case "SUBMIT" -> "提交报修";
            case "ASSIGN" -> "派单";
            case "TRANSFER" -> "转派";
            case "ACCEPT" -> "接单";
            case "START" -> "开始处理";
            case "FINISH" -> "提交完工";
            case "PASS" -> "验收通过";
            case "REJECT_ACCEPT" -> "验收不通过";
            case "REJECT" -> "驳回";
            case "CANCEL" -> "取消";
            case "RETURN" -> "退回";
            case "CONFIRM_FEE" -> "费用确认归集";
            default -> action;
        };
    }

    private String ownerName(Long ownerId) {
        Owner owner = ownerMapper.selectById(ownerId);
        return owner == null ? null : owner.getName();
    }
}
