package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.BillDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.BillAdjustLog;
import com.community.property.entity.BillDetail;
import com.community.property.entity.Building;
import com.community.property.entity.Community;
import com.community.property.entity.FeeItem;
import com.community.property.entity.FeeRule;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.Payment;
import com.community.property.entity.Receipt;
import com.community.property.entity.RepairOrder;
import com.community.property.entity.RepairFee;
import com.community.property.entity.SysUser;
import com.community.property.enums.BillStatus;
import com.community.property.enums.CalcMode;
import com.community.property.enums.FeeSource;
import com.community.property.enums.NoticeType;
import com.community.property.enums.PayMethod;
import com.community.property.mapper.BillAdjustLogMapper;
import com.community.property.mapper.BillDetailMapper;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.BuildingMapper;
import com.community.property.mapper.CommunityMapper;
import com.community.property.mapper.FeeItemMapper;
import com.community.property.mapper.FeeRuleMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.PaymentMapper;
import com.community.property.mapper.ReceiptMapper;
import com.community.property.mapper.RepairOrderMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.security.SecurityUtils;
import com.community.property.util.BizNoGenerator;
import com.community.property.util.MaskUtils;
import com.community.property.util.MoneyUtils;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 账单：出账、查询、调整、作废、欠费清单、滞纳金以及工单费用归集
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillService {

    private final BillMapper billMapper;
    private final BillDetailMapper billDetailMapper;
    private final BillAdjustLogMapper billAdjustLogMapper;
    private final HouseMapper houseMapper;
    private final BuildingMapper buildingMapper;
    private final CommunityMapper communityMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final FeeItemMapper feeItemMapper;
    private final FeeRuleMapper feeRuleMapper;
    private final PaymentMapper paymentMapper;
    private final ReceiptMapper receiptMapper;
    private final RepairOrderMapper repairOrderMapper;
    private final SysUserMapper userMapper;
    private final NoticeService noticeService;
    private final ObjectMapper objectMapper;

    @Value("${property.bill.due-day:15}")
    private int dueDay;

    private record LadderTier(BigDecimal max, BigDecimal price) {
    }

    // ------------------------------------------------------------------ 出账

    /**
     * 统一出账：手动出账与定时出账共用同一逻辑，靠唯一索引 + 存在性判断保证重复执行不产生重复账单
     */
    @Transactional
    public BillDtos.GenerateResult generate(BillDtos.GenerateRequest request, boolean scheduled, Long operatorId) {
        String period = request.period();
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.parse(period, DateTimeFormatter.ofPattern("yyyy-MM"));
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "账期格式应为 yyyy-MM");
        }
        LocalDate dueDate = dueDateOf(yearMonth);

        List<House> houses = houseMapper.selectBillableHouses(request.communityId());
        if (request.buildingId() != null) {
            houses = houses.stream().filter(h -> request.buildingId().equals(h.getBuildingId())).toList();
        }
        List<FeeItem> feeItems = feeItemMapper.selectList(new LambdaQueryWrapper<FeeItem>()
                .eq(FeeItem::getStatus, "ENABLED"));
        if (request.feeItemIds() != null && !request.feeItemIds().isEmpty()) {
            feeItems = feeItems.stream().filter(item -> request.feeItemIds().contains(item.getId())).toList();
        }
        feeItems = feeItems.stream()
                .filter(item -> !CalcMode.BY_WORK_ORDER.name().equals(item.getCalcMode()))
                .toList();
        if (houses.isEmpty() || feeItems.isEmpty()) {
            return BillDtos.GenerateResult.builder().generatedCount(0).skippedCount(0)
                    .totalAmount(MoneyUtils.zero()).period(period).build();
        }

        Map<Long, List<FeeRule>> rules = feeRuleMapper.selectList(new LambdaQueryWrapper<FeeRule>()
                        .eq(FeeRule::getStatus, "ENABLED"))
                .stream().collect(Collectors.groupingBy(FeeRule::getFeeItemId));

        int generated = 0;
        int skipped = 0;
        BigDecimal total = BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();

        for (House house : houses) {
            for (FeeItem item : feeItems) {
                FeeRule rule = resolveRule(rules.get(item.getId()), house);
                BigDecimal unitPrice = rule != null ? rule.getUnitPrice() : item.getUnitPrice();
                String calcModeName = rule != null ? rule.getCalcMode() : item.getCalcMode();
                String ladderRule = rule != null ? rule.getLadderRule() : item.getLadderRule();
                if (unitPrice == null) {
                    unitPrice = BigDecimal.ZERO;
                }
                BigDecimal quantity = BigDecimal.ONE;
                BigDecimal amount;

                CalcMode calcMode;
                try {
                    calcMode = CalcMode.valueOf(calcModeName);
                } catch (Exception ex) {
                    log.warn("未知计费方式 {}", calcModeName);
                    skipped++;
                    continue;
                }
                switch (calcMode) {
                    case BY_AREA -> {
                        quantity = MoneyUtils.scale(house.getArea());
                        amount = quantity.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP);
                    }
                    case BY_PARKING -> {
                        if (!StringUtils.hasText(house.getParkingNo())) {
                            skipped++;
                            continue;
                        }
                        quantity = BigDecimal.ONE;
                        amount = unitPrice.setScale(2, RoundingMode.HALF_UP);
                    }
                    case LADDER -> {
                        quantity = MoneyUtils.scale(house.getArea());
                        amount = calcLadder(ladderRule, quantity);
                    }
                    case FIXED -> {
                        quantity = BigDecimal.ONE;
                        amount = unitPrice.setScale(2, RoundingMode.HALF_UP);
                    }
                    default -> {
                        skipped++;
                        continue;
                    }
                }
                if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                    skipped++;
                    continue;
                }
                boolean exists = billMapper.selectCount(new LambdaQueryWrapper<Bill>()
                        .eq(Bill::getHouseId, house.getId())
                        .eq(Bill::getFeeItemId, item.getId())
                        .eq(Bill::getPeriod, period)) > 0;
                if (exists) {
                    skipped++;
                    continue;
                }

                Bill bill = new Bill();
                bill.setBillNo(BizNoGenerator.billNo(now, period));
                bill.setHouseId(house.getId());
                bill.setOwnerId(resolvePrimaryOwner(house.getId()));
                bill.setFeeItemId(item.getId());
                bill.setPeriod(period);
                bill.setArea(house.getArea());
                bill.setQuantity(quantity);
                bill.setUnitPrice(unitPrice);
                bill.setPrincipalAmount(amount);
                bill.setLateFee(MoneyUtils.zero());
                bill.setDiscountAmount(MoneyUtils.zero());
                bill.setReceivableAmount(amount);
                bill.setPaidAmount(MoneyUtils.zero());
                bill.setStatus(BillStatus.UNPAID.name());
                bill.setDueDate(dueDate);
                bill.setGenerateType(scheduled ? "SCHEDULED" : "MANUAL");
                bill.setGeneratedBy(operatorId);
                bill.setGeneratedAt(now);
                bill.setVersion(0);
                billMapper.insert(bill);

                BillDetail detail = new BillDetail();
                detail.setBillId(bill.getId());
                detail.setFeeItemId(item.getId());
                detail.setItemName(item.getName());
                detail.setSourceType(FeeSource.FEE_ITEM.name());
                detail.setQuantity(quantity);
                detail.setUnitPrice(unitPrice);
                detail.setAmount(amount);
                detail.setCalcDesc(buildCalcDesc(item, house, quantity, unitPrice, calcMode));
                billDetailMapper.insert(detail);

                notifyOwner(bill, item, house);
                generated++;
                total = total.add(amount);
            }
        }
        log.info("出账完成 period={} 生成 {} 条，跳过 {} 条，应收合计 {}", period, generated, skipped, total);
        return BillDtos.GenerateResult.builder()
                .generatedCount(generated)
                .skippedCount(skipped)
                .totalAmount(MoneyUtils.scale(total))
                .period(period)
                .build();
    }

    private String buildCalcDesc(FeeItem item, House house, BigDecimal quantity, BigDecimal unitPrice, CalcMode mode) {
        return switch (mode) {
            case BY_AREA -> item.getName() + "：建筑面积 " + house.getArea() + " ㎡ × " + unitPrice + " 元/㎡";
            case BY_PARKING -> item.getName() + "：车位 " + house.getParkingNo() + " × " + unitPrice + " 元";
            case LADDER -> item.getName() + "：按阶梯规则计费，面积 " + quantity + " ㎡";
            case FIXED -> item.getName() + "：固定金额 " + unitPrice + " 元";
            default -> item.getName();
        };
    }

    private void notifyOwner(Bill bill, FeeItem item, House house) {
        if (bill.getOwnerId() == null) {
            return;
        }
        SysUser user = userMapper.selectByOwnerId(bill.getOwnerId());
        if (user == null) {
            return;
        }
        noticeService.push(user.getId(), NoticeType.BILL_GENERATED, "账单生成提醒",
                String.format("房屋 %s 的 %s（账期 %s）账单已生成，应收 %.2f 元，请及时缴费。",
                        house.getHouseNo(), item.getName(), bill.getPeriod(),
                        bill.getReceivableAmount().doubleValue()), bill.getId());
    }

    private BigDecimal calcLadder(String ladderRule, BigDecimal area) {
        if (!StringUtils.hasText(ladderRule)) {
            return BigDecimal.ZERO;
        }
        try {
            List<LadderTier> tiers = objectMapper.readValue(ladderRule, new TypeReference<List<LadderTier>>() {
            });
            return tiers.stream()
                    .filter(tier -> area.compareTo(tier.max()) <= 0)
                    .findFirst()
                    .map(tier -> area.multiply(tier.price()).setScale(2, RoundingMode.HALF_UP))
                    .orElseGet(() -> tiers.isEmpty() ? BigDecimal.ZERO
                            : area.multiply(tiers.get(tiers.size() - 1).price()).setScale(2, RoundingMode.HALF_UP));
        } catch (Exception ex) {
            log.warn("阶梯规则解析失败：{}", ladderRule);
            return BigDecimal.ZERO;
        }
    }

    private FeeRule resolveRule(List<FeeRule> rules, House house) {
        if (rules == null || rules.isEmpty()) {
            return null;
        }
        LocalDate today = LocalDate.now();
        return rules.stream()
                .filter(rule -> rule.getEffectiveDate() == null || !rule.getEffectiveDate().isAfter(today))
                .filter(rule -> rule.getBuildingId() == null || rule.getBuildingId().equals(house.getBuildingId()))
                .filter(rule -> rule.getCommunityId() == null || rule.getCommunityId().equals(house.getCommunityId()))
                .max(Comparator.comparingInt(rule -> rule.getBuildingId() != null ? 2
                        : rule.getCommunityId() != null ? 1 : 0))
                .orElse(null);
    }

    private LocalDate dueDateOf(YearMonth period) {
        YearMonth dueMonth = period.plusMonths(1);
        int day = Math.min(dueDay, dueMonth.lengthOfMonth());
        return dueMonth.atDay(day);
    }

    public Long resolvePrimaryOwner(Long houseId) {
        List<OwnerHouse> bindings = ownerHouseMapper.selectActiveByHouseId(houseId);
        return bindings.stream()
                .filter(binding -> Integer.valueOf(1).equals(binding.getPrimaryFlag()))
                .map(OwnerHouse::getOwnerId)
                .findFirst()
                .orElse(bindings.isEmpty() ? null : bindings.get(0).getOwnerId());
    }

    // ------------------------------------------------------------------ 查询

    public PageResult<BillDtos.BillView> pageBills(String period, Long houseId, Long ownerId, Long feeItemId,
                                                   String status, String keyword, LocalDate start, LocalDate end,
                                                   long page, long size) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<Bill>()
                .eq(StringUtils.hasText(period), Bill::getPeriod, period)
                .eq(houseId != null, Bill::getHouseId, houseId)
                .eq(ownerId != null, Bill::getOwnerId, ownerId)
                .eq(feeItemId != null, Bill::getFeeItemId, feeItemId)
                .eq(StringUtils.hasText(status), Bill::getStatus, status)
                .like(StringUtils.hasText(keyword), Bill::getBillNo, keyword)
                .ge(start != null, Bill::getGeneratedAt, start == null ? null : start.atStartOfDay())
                .le(end != null, Bill::getGeneratedAt, end == null ? null : end.atTime(23, 59, 59))
                .orderByDesc(Bill::getPeriod)
                .orderByDesc(Bill::getId);
        if (SecurityUtils.isOwner()) {
            List<Long> houseIds = ownerHouseMapper.selectActiveByOwnerId(SecurityUtils.currentOwnerId())
                    .stream().map(OwnerHouse::getHouseId).toList();
            if (houseIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(Bill::getHouseId, houseIds);
        }
        Page<Bill> result = billMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), toViews(result.getRecords()));
    }

    public List<BillDtos.BillView> toViews(List<Bill> bills) {
        if (bills.isEmpty()) {
            return List.of();
        }
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, String> communities = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        Map<Long, String> buildings = buildingMapper.selectList(null).stream()
                .collect(Collectors.toMap(Building::getId, Building::getName));
        Map<Long, Owner> owners = ownerMapper.selectList(null).stream()
                .collect(Collectors.toMap(Owner::getId, Function.identity()));
        Map<Long, String> feeItems = feeItemMapper.selectList(null).stream()
                .collect(Collectors.toMap(FeeItem::getId, FeeItem::getName));
        List<Long> orderIds = bills.stream().map(Bill::getRepairOrderId)
                .filter(java.util.Objects::nonNull).toList();
        Map<Long, String> orderNos = orderIds.isEmpty() ? Map.of()
                : repairOrderMapper.selectList(new LambdaQueryWrapper<RepairOrder>().in(RepairOrder::getId, orderIds))
                .stream().collect(Collectors.toMap(RepairOrder::getId, RepairOrder::getOrderNo));

        return bills.stream().map(bill -> {
            House house = houses.get(bill.getHouseId());
            Owner owner = bill.getOwnerId() == null ? null : owners.get(bill.getOwnerId());
            return BillDtos.BillView.builder()
                    .id(bill.getId())
                    .billNo(bill.getBillNo())
                    .houseId(bill.getHouseId())
                    .houseNo(house == null ? null : house.getHouseNo())
                    .communityName(house == null ? null : communities.get(house.getCommunityId()))
                    .buildingName(house == null ? null : buildings.get(house.getBuildingId()))
                    .ownerId(bill.getOwnerId())
                    .ownerName(owner == null ? null : owner.getName())
                    .maskedPhone(owner == null ? null : MaskUtils.maskPhone(owner.getPhone()))
                    .feeItemId(bill.getFeeItemId())
                    .feeItemName(feeItems.get(bill.getFeeItemId()))
                    .period(bill.getPeriod())
                    .area(bill.getArea())
                    .quantity(bill.getQuantity())
                    .unitPrice(bill.getUnitPrice())
                    .principalAmount(bill.getPrincipalAmount())
                    .lateFee(bill.getLateFee())
                    .discountAmount(bill.getDiscountAmount())
                    .receivableAmount(bill.getReceivableAmount())
                    .paidAmount(bill.getPaidAmount())
                    .pendingAmount(MoneyUtils.scale(bill.getReceivableAmount().subtract(bill.getPaidAmount())))
                    .status(bill.getStatus())
                    .statusLabel(BillStatus.labelOf(bill.getStatus()))
                    .dueDate(bill.getDueDate())
                    .generatedAt(bill.getGeneratedAt())
                    .generateType(bill.getGenerateType())
                    .repairOrderId(bill.getRepairOrderId())
                    .repairOrderNo(bill.getRepairOrderId() == null ? null : orderNos.get(bill.getRepairOrderId()))
                    .remark(bill.getRemark())
                    .overdueDays(overdueDays(bill))
                    .build();
        }).toList();
    }

    private Long overdueDays(Bill bill) {
        if (bill.getDueDate() == null || bill.getStatus() == null) {
            return 0L;
        }
        BillStatus status = BillStatus.valueOf(bill.getStatus());
        if (!status.payable()) {
            return 0L;
        }
        long days = ChronoUnit.DAYS.between(bill.getDueDate(), LocalDate.now());
        return Math.max(days, 0);
    }

    public BillDtos.BillView getBillDetail(Long id) {
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        checkBillScope(bill);
        BillDtos.BillView view = toViews(List.of(bill)).get(0);

        List<BillDetail> details = billDetailMapper.selectList(new LambdaQueryWrapper<BillDetail>()
                .eq(BillDetail::getBillId, id).orderByAsc(BillDetail::getId));
        List<Long> orderIds = details.stream().map(BillDetail::getSourceId)
                .filter(java.util.Objects::nonNull).toList();
        Map<Long, String> orderNos = orderIds.isEmpty() ? Map.of()
                : repairOrderMapper.selectList(new LambdaQueryWrapper<RepairOrder>().in(RepairOrder::getId, orderIds))
                .stream().collect(Collectors.toMap(RepairOrder::getId, RepairOrder::getOrderNo));
        view.setDetails(details.stream().map(detail -> BillDtos.BillDetailView.builder()
                        .id(detail.getId())
                        .itemName(detail.getItemName())
                        .sourceType(detail.getSourceType())
                        .sourceLabel(sourceLabel(detail.getSourceType()))
                        .sourceId(detail.getSourceId())
                        .sourceNo(detail.getSourceType().equals(FeeSource.WORK_ORDER.name())
                                && detail.getSourceId() != null ? orderNos.get(detail.getSourceId()) : null)
                        .quantity(detail.getQuantity())
                        .unitPrice(detail.getUnitPrice())
                        .amount(detail.getAmount())
                        .calcDesc(detail.getCalcDesc())
                        .build())
                .toList());

        List<Payment> payments = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getBillId, id)
                .eq(Payment::getPayStatus, "SUCCESS")
                .orderByAsc(Payment::getPayTime));
        List<Receipt> receipts = payments.isEmpty() ? List.of()
                : receiptMapper.selectList(new LambdaQueryWrapper<Receipt>()
                .in(Receipt::getPaymentNo, payments.stream().map(Payment::getPaymentNo).toList()));
        Map<String, Long> receiptIds = receipts.stream()
                .collect(Collectors.toMap(Receipt::getPaymentNo, Receipt::getId));
        view.setPayments(payments.stream().map(payment -> BillDtos.BillPaymentBrief.builder()
                        .paymentId(payment.getId())
                        .paymentNo(payment.getPaymentNo())
                        .amount(payment.getAmount())
                        .payMethod(payment.getPayMethod())
                        .payMethodLabel(payMethodLabel(payment.getPayMethod()))
                        .payTime(payment.getPayTime())
                        .receiptId(receiptIds.get(payment.getPaymentNo()))
                        .build())
                .toList());
        return view;
    }

    private String sourceLabel(String sourceType) {
        for (FeeSource source : FeeSource.values()) {
            if (source.name().equals(sourceType)) {
                return source.getLabel();
            }
        }
        return sourceType;
    }

    private String payMethodLabel(String method) {
        for (PayMethod item : PayMethod.values()) {
            if (item.name().equals(method)) {
                return item.getLabel();
            }
        }
        return method;
    }

    public void checkBillScope(Bill bill) {
        if (!SecurityUtils.isOwner()) {
            return;
        }
        Long ownerId = SecurityUtils.currentOwnerId();
        boolean ownHouse = ownerHouseMapper.countActiveBinding(bill.getHouseId(), ownerId) > 0;
        if (!ownHouse) {
            throw new BusinessException(ErrorCode.DATA_SCOPE_DENIED);
        }
    }

    // ------------------------------------------------------------------ 调整与作废

    @Transactional
    public void adjust(Long id, BillDtos.AdjustRequest request) {
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        if (!BillStatus.valueOf(bill.getStatus()).payable()) {
            throw new BusinessException(ErrorCode.BILL_NOT_PAYABLE, "只有待缴费或部分缴费的账单可以调整");
        }
        BigDecimal discount = request.discountAmount() == null ? bill.getDiscountAmount() : MoneyUtils.scale(request.discountAmount());
        BigDecimal lateFee = request.lateFee() == null ? bill.getLateFee() : MoneyUtils.scale(request.lateFee());
        if (discount.compareTo(BigDecimal.ZERO) < 0 || lateFee.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "减免金额与滞纳金不能为负数");
        }
        BigDecimal receivable = MoneyUtils.scale(
                bill.getPrincipalAmount().subtract(discount).add(lateFee));
        if (receivable.compareTo(bill.getPaidAmount()) < 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "调整后应收金额不能小于已收金额");
        }
        BigDecimal before = bill.getReceivableAmount();
        bill.setDiscountAmount(discount);
        bill.setLateFee(lateFee);
        bill.setReceivableAmount(receivable);
        bill.setStatus(receivable.compareTo(bill.getPaidAmount()) == 0
                ? BillStatus.PAID.name()
                : bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? BillStatus.PARTIAL.name() : BillStatus.UNPAID.name());
        if (bill.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0 && bill.getPaidAmount().compareTo(BigDecimal.ZERO) == 0
                && receivable.compareTo(BigDecimal.ZERO) == 0) {
            bill.setStatus(BillStatus.REDUCED.name());
        }
        billMapper.updateById(bill);

        saveAdjustLog(bill.getId(), "AMOUNT", before, receivable, request.reason());
    }

    @Transactional
    public void voidBill(Long id, String reason) {
        Bill bill = billMapper.selectById(id);
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        if (BillStatus.VOID.name().equals(bill.getStatus())) {
            throw new BusinessException(ErrorCode.BILL_VOIDED);
        }
        if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该账单已有收款记录，请先退款后再作废");
        }
        BigDecimal before = bill.getReceivableAmount();
        bill.setStatus(BillStatus.VOID.name());
        bill.setReceivableAmount(before);
        billMapper.updateById(bill);
        saveAdjustLog(bill.getId(), "VOID", before, MoneyUtils.zero(), reason);
    }

    private void saveAdjustLog(Long billId, String type, BigDecimal before, BigDecimal after, String reason) {
        BillAdjustLog log = new BillAdjustLog();
        log.setBillId(billId);
        log.setAdjustType(type);
        log.setBeforeAmount(before);
        log.setAfterAmount(after);
        log.setAdjustAmount(after.subtract(before));
        log.setReason(reason);
        log.setOperatorId(SecurityUtils.currentUserId());
        log.setOperatorName(SecurityUtils.currentUser().getRealName());
        billAdjustLogMapper.insert(log);
    }

    // ------------------------------------------------------------------ 欠费与导出

    public PageResult<BillDtos.BillView> pageArrears(Long communityId, String period, long page, long size) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<Bill>()
                .in(Bill::getStatus, BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt(Bill::getDueDate, LocalDate.now())
                .eq(StringUtils.hasText(period), Bill::getPeriod, period)
                .orderByAsc(Bill::getDueDate)
                .orderByAsc(Bill::getId);
        Page<Bill> result = billMapper.selectPage(Page.of(page, size), wrapper);
        List<BillDtos.BillView> views = toViews(result.getRecords());
        if (communityId != null) {
            views = views.stream()
                    .filter(view -> {
                        House house = houseMapper.selectById(view.getHouseId());
                        return house != null && communityId.equals(house.getCommunityId());
                    })
                    .toList();
        }
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), views);
    }

    public String exportCsv(String period, String status, Long communityId) {
        LambdaQueryWrapper<Bill> wrapper = new LambdaQueryWrapper<Bill>()
                .eq(StringUtils.hasText(period), Bill::getPeriod, period)
                .eq(StringUtils.hasText(status), Bill::getStatus, status)
                .orderByAsc(Bill::getHouseId)
                .last("LIMIT 20000");
        List<Bill> bills = billMapper.selectList(wrapper);
        if (communityId != null) {
            List<Long> houseIds = houseMapper.selectList(new LambdaQueryWrapper<House>()
                            .eq(House::getCommunityId, communityId))
                    .stream().map(House::getId).toList();
            bills = bills.stream().filter(bill -> houseIds.contains(bill.getHouseId())).toList();
        }
        StringBuilder builder = new StringBuilder("\uFEFF");
        builder.append("账单编号,房屋,业主,收费项目,账期,计费面积,数量,单价,本金,滞纳金,减免,应收金额,已收金额,待收金额,状态,缴费截止日,关联工单\n");
        for (BillDtos.BillView view : toViews(bills)) {
            builder.append(csv(view.getBillNo())).append(',')
                    .append(csv(view.getHouseNo())).append(',')
                    .append(csv(view.getOwnerName())).append(',')
                    .append(csv(view.getFeeItemName())).append(',')
                    .append(csv(view.getPeriod())).append(',')
                    .append(view.getArea()).append(',')
                    .append(view.getQuantity()).append(',')
                    .append(view.getUnitPrice()).append(',')
                    .append(view.getPrincipalAmount()).append(',')
                    .append(view.getLateFee()).append(',')
                    .append(view.getDiscountAmount()).append(',')
                    .append(view.getReceivableAmount()).append(',')
                    .append(view.getPaidAmount()).append(',')
                    .append(view.getPendingAmount()).append(',')
                    .append(csv(view.getStatusLabel())).append(',')
                    .append(view.getDueDate() == null ? "" : view.getDueDate()).append(',')
                    .append(csv(view.getRepairOrderNo())).append('\n');
        }
        return builder.toString();
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        return escaped.contains(",") ? "\"" + escaped + "\"" : escaped;
    }

    // ------------------------------------------------------------------ 滞纳金与工单归集

    /**
     * 计算逾期账单滞纳金：本金 × 日费率 × 逾期天数，重复执行结果一致
     */
    @Transactional
    public int applyLateFee() {
        List<Bill> bills = billMapper.selectList(new LambdaQueryWrapper<Bill>()
                .in(Bill::getStatus, BillStatus.UNPAID.name(), BillStatus.PARTIAL.name())
                .lt(Bill::getDueDate, LocalDate.now()));
        if (bills.isEmpty()) {
            return 0;
        }
        Map<Long, FeeItem> items = feeItemMapper.selectList(null).stream()
                .collect(Collectors.toMap(FeeItem::getId, Function.identity()));
        int updated = 0;
        for (Bill bill : bills) {
            FeeItem item = items.get(bill.getFeeItemId());
            if (item == null || item.getLateFeeRate() == null
                    || item.getLateFeeRate().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            long days = ChronoUnit.DAYS.between(bill.getDueDate(), LocalDate.now());
            BigDecimal lateFee = bill.getPrincipalAmount()
                    .multiply(item.getLateFeeRate())
                    .multiply(BigDecimal.valueOf(Math.max(days, 0)))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal receivable = MoneyUtils.scale(
                    bill.getPrincipalAmount().subtract(bill.getDiscountAmount()).add(lateFee));
            if (lateFee.compareTo(bill.getLateFee()) == 0 && receivable.compareTo(bill.getReceivableAmount()) == 0) {
                continue;
            }
            bill.setLateFee(lateFee);
            bill.setReceivableAmount(receivable);
            billMapper.updateById(bill);
            updated++;
        }
        return updated;
    }

    /**
     * 工单费用归集：同一房屋 + 维修费 + 同一账期存在未结清账单时累加，否则新建账单
     * 该方法由 RepairOrderService 在同一事务内调用，失败整体回滚
     */
    @Transactional
    public Bill appendWorkOrderFee(RepairOrder order, RepairFee fee, Long operatorId) {
        FeeItem repairFeeItem = feeItemMapper.selectByCode("REPAIR_FEE");
        if (repairFeeItem == null) {
            throw new BusinessException(ErrorCode.FEE_ITEM_NOT_FOUND, "缺少维修费收费项目");
        }
        String period = YearMonth.now().toString();
        BigDecimal amount = MoneyUtils.scale(fee.getTotalFee());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "工单费用必须大于 0");
        }
        Bill existing = billMapper.selectOne(new LambdaQueryWrapper<Bill>()
                .eq(Bill::getHouseId, order.getHouseId())
                .eq(Bill::getFeeItemId, repairFeeItem.getId())
                .eq(Bill::getPeriod, period)
                .last("LIMIT 1"));

        if (existing == null) {
            Bill bill = new Bill();
            bill.setBillNo(BizNoGenerator.billNo(LocalDateTime.now(), period));
            bill.setHouseId(order.getHouseId());
            bill.setOwnerId(order.getOwnerId() != null ? order.getOwnerId() : resolvePrimaryOwner(order.getHouseId()));
            bill.setFeeItemId(repairFeeItem.getId());
            bill.setPeriod(period);
            bill.setArea(BigDecimal.ZERO);
            bill.setQuantity(BigDecimal.ONE);
            bill.setUnitPrice(amount);
            bill.setPrincipalAmount(amount);
            bill.setLateFee(MoneyUtils.zero());
            bill.setDiscountAmount(MoneyUtils.zero());
            bill.setReceivableAmount(amount);
            bill.setPaidAmount(MoneyUtils.zero());
            bill.setStatus(BillStatus.UNPAID.name());
            bill.setDueDate(dueDateOf(YearMonth.now()));
            bill.setGenerateType("WORK_ORDER");
            bill.setGeneratedBy(operatorId);
            bill.setGeneratedAt(LocalDateTime.now());
            bill.setRepairOrderId(order.getId());
            bill.setRemark("由工单 " + order.getOrderNo() + " 归集生成");
            bill.setVersion(0);
            billMapper.insert(bill);

            BillDetail detail = new BillDetail();
            detail.setBillId(bill.getId());
            detail.setFeeItemId(repairFeeItem.getId());
            detail.setItemName("维修费（工单 " + order.getOrderNo() + "）");
            detail.setSourceType(FeeSource.WORK_ORDER.name());
            detail.setSourceId(order.getId());
            detail.setQuantity(BigDecimal.ONE);
            detail.setUnitPrice(amount);
            detail.setAmount(amount);
            detail.setCalcDesc(fee.getItemDesc());
            billDetailMapper.insert(detail);

            notifyWorkOrderBill(bill, amount);
            return bill;
        }

        if (BillStatus.VOID.name().equals(existing.getStatus())) {
            throw new BusinessException(ErrorCode.BILL_VOIDED, "该账期维修费账单已作废，无法归集，请联系财务处理");
        }
        BigDecimal before = existing.getReceivableAmount();
        existing.setPrincipalAmount(existing.getPrincipalAmount().add(amount));
        existing.setReceivableAmount(MoneyUtils.scale(
                existing.getPrincipalAmount().subtract(existing.getDiscountAmount()).add(existing.getLateFee())));
        existing.setRepairOrderId(order.getId());
        refreshStatus(existing);
        billMapper.updateById(existing);

        BillDetail detail = new BillDetail();
        detail.setBillId(existing.getId());
        detail.setFeeItemId(repairFeeItem.getId());
        detail.setItemName("维修费（工单 " + order.getOrderNo() + "）");
        detail.setSourceType(FeeSource.WORK_ORDER.name());
        detail.setSourceId(order.getId());
        detail.setQuantity(BigDecimal.ONE);
        detail.setUnitPrice(amount);
        detail.setAmount(amount);
        detail.setCalcDesc(fee.getItemDesc());
        billDetailMapper.insert(detail);

        BillAdjustLog adjustLog = new BillAdjustLog();
        adjustLog.setBillId(existing.getId());
        adjustLog.setAdjustType("WORK_ORDER_APPEND");
        adjustLog.setBeforeAmount(before);
        adjustLog.setAfterAmount(existing.getReceivableAmount());
        adjustLog.setAdjustAmount(existing.getReceivableAmount().subtract(before));
        adjustLog.setReason("工单 " + order.getOrderNo() + " 费用累加到原账单");
        adjustLog.setOperatorId(operatorId);
        adjustLog.setOperatorName(SecurityUtils.currentUserOrNull() == null ? "定时任务"
                : SecurityUtils.currentUserOrNull().getRealName());
        billAdjustLogMapper.insert(adjustLog);

        notifyWorkOrderBill(existing, amount);
        return existing;
    }

    private void notifyWorkOrderBill(Bill bill, BigDecimal amount) {
        if (bill.getOwnerId() == null) {
            return;
        }
        SysUser user = userMapper.selectByOwnerId(bill.getOwnerId());
        if (user == null) {
            return;
        }
        noticeService.push(user.getId(), NoticeType.BILL_GENERATED, "维修费已计入账单",
                String.format("本次维修费用 %.2f 元已计入账单 %s（账期 %s），可在账单详情查看。",
                        amount.doubleValue(), bill.getBillNo(), bill.getPeriod()), bill.getId());
    }

    public void refreshStatus(Bill bill) {
        int compare = bill.getPaidAmount().compareTo(bill.getReceivableAmount());
        if (compare >= 0) {
            bill.setStatus(bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0
                    ? BillStatus.PAID.name() : BillStatus.UNPAID.name());
        } else if (bill.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            bill.setStatus(BillStatus.PARTIAL.name());
        } else {
            bill.setStatus(BillStatus.UNPAID.name());
        }
    }

    public Optional<Bill> findByNo(String billNo) {
        return Optional.ofNullable(billMapper.selectOne(new LambdaQueryWrapper<Bill>()
                .eq(Bill::getBillNo, billNo).last("LIMIT 1")));
    }

    public Map<Long, String> houseNoMap(List<Long> houseIds) {
        if (houseIds == null || houseIds.isEmpty()) {
            return new HashMap<>();
        }
        return houseMapper.selectList(new LambdaQueryWrapper<House>().in(House::getId, houseIds)).stream()
                .collect(Collectors.toMap(House::getId, House::getHouseNo));
    }

    public List<Bill> listByBillIds(List<Long> ids) {
        return ids.isEmpty() ? new ArrayList<>() : billMapper.selectList(new LambdaQueryWrapper<Bill>().in(Bill::getId, ids));
    }
}
