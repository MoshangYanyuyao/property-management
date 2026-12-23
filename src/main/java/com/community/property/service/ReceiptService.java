package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.PaymentDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.FeeItem;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.Payment;
import com.community.property.entity.Receipt;
import com.community.property.entity.SysUser;
import com.community.property.enums.PayMethod;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.FeeItemMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.ReceiptMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import com.community.property.util.BizNoGenerator;
import com.community.property.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 电子收据：生成、查询、打印与补打留痕
 */
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptMapper receiptMapper;
    private final BillMapper billMapper;
    private final HouseMapper houseMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final FeeItemMapper feeItemMapper;
    private final SysUserMapper userMapper;

    @Transactional
    public Receipt create(Payment payment, Bill bill) {
        Receipt existing = receiptMapper.selectByPaymentNo(payment.getPaymentNo());
        if (existing != null) {
            return existing;
        }
        Owner owner = bill.getOwnerId() == null ? null : ownerMapper.selectById(bill.getOwnerId());
        House house = houseMapper.selectById(bill.getHouseId());
        FeeItem item = feeItemMapper.selectById(bill.getFeeItemId());
        SysUser operator = payment.getOperatorId() == null ? null : userMapper.selectById(payment.getOperatorId());

        Receipt receipt = new Receipt();
        receipt.setReceiptNo(BizNoGenerator.receiptNo(LocalDateTime.now()));
        receipt.setPaymentNo(payment.getPaymentNo());
        receipt.setBillId(bill.getId());
        receipt.setOwnerName(owner == null ? "" : owner.getName());
        receipt.setHouseNo(house == null ? "" : house.getHouseNo());
        receipt.setFeeItemName(item == null ? "" : item.getName());
        receipt.setPeriod(bill.getPeriod());
        receipt.setAmount(MoneyUtils.scale(payment.getAmount()));
        receipt.setAmountCn(MoneyUtils.toChinese(payment.getAmount()));
        receipt.setPayMethod(payment.getPayMethod());
        receipt.setPayee(PayMethod.CASH.name().equals(payment.getPayMethod()) && operator != null
                ? operator.getRealName() : payMethodLabel(payment.getPayMethod()));
        receipt.setPayTime(payment.getPayTime() == null ? LocalDateTime.now() : payment.getPayTime());
        receipt.setPrintCount(0);
        receiptMapper.insert(receipt);
        return receipt;
    }

    public PageResult<PaymentDtos.ReceiptView> page(String keyword, LocalDate start, LocalDate end, long page, long size) {
        LambdaQueryWrapper<Receipt> wrapper = new LambdaQueryWrapper<Receipt>()
                .and(StringUtils.hasText(keyword), w -> w.like(Receipt::getReceiptNo, keyword)
                        .or().like(Receipt::getOwnerName, keyword)
                        .or().like(Receipt::getHouseNo, keyword)
                        .or().like(Receipt::getPaymentNo, keyword))
                .ge(start != null, Receipt::getPayTime, start == null ? null : start.atStartOfDay())
                .le(end != null, Receipt::getPayTime, end == null ? null : end.atTime(23, 59, 59))
                .orderByDesc(Receipt::getPayTime);
        if (SecurityUtils.isOwner()) {
            List<Long> billIds = ownerBillIds(SecurityUtils.currentOwnerId());
            if (billIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(Receipt::getBillId, billIds);
        }
        if (SecurityUtils.isServiceOnly()) {
            wrapper.eq(Receipt::getPayee, SecurityUtils.currentUser().getRealName());
        }
        Page<Receipt> result = receiptMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(this::toView).toList());
    }

    private List<Long> ownerBillIds(Long ownerId) {
        List<Long> houseIds = ownerHouseMapper.selectActiveByOwnerId(ownerId).stream()
                .map(OwnerHouse::getHouseId).toList();
        if (houseIds.isEmpty()) {
            return List.of();
        }
        return billMapper.selectList(new LambdaQueryWrapper<Bill>().in(Bill::getHouseId, houseIds))
                .stream().map(Bill::getId).toList();
    }

    public PaymentDtos.ReceiptView get(Long id) {
        Receipt receipt = receiptMapper.selectById(id);
        if (receipt == null) {
            throw new BusinessException(ErrorCode.RECEIPT_NOT_FOUND);
        }
        if (SecurityUtils.isOwner()) {
            Bill bill = billMapper.selectById(receipt.getBillId());
            if (bill == null || ownerHouseMapper.countActiveBinding(bill.getHouseId(), SecurityUtils.currentOwnerId()) == 0) {
                throw new BusinessException(ErrorCode.DATA_SCOPE_DENIED);
            }
        }
        return toView(receipt);
    }

    @Transactional
    public PaymentDtos.ReceiptView reprint(Long id) {
        Receipt receipt = receiptMapper.selectById(id);
        if (receipt == null) {
            throw new BusinessException(ErrorCode.RECEIPT_NOT_FOUND);
        }
        LoginUser loginUser = SecurityUtils.currentUser();
        receipt.setPrintCount(receipt.getPrintCount() == null ? 1 : receipt.getPrintCount() + 1);
        receipt.setLastPrintAt(LocalDateTime.now());
        receipt.setLastPrintBy(loginUser.getId());
        receipt.setLastPrintName(loginUser.getRealName());
        receiptMapper.updateById(receipt);
        return toView(receipt);
    }

    private PaymentDtos.ReceiptView toView(Receipt receipt) {
        Bill bill = billMapper.selectById(receipt.getBillId());
        return PaymentDtos.ReceiptView.builder()
                .id(receipt.getId())
                .receiptNo(receipt.getReceiptNo())
                .paymentNo(receipt.getPaymentNo())
                .billId(receipt.getBillId())
                .billNo(bill == null ? null : bill.getBillNo())
                .ownerName(receipt.getOwnerName())
                .houseNo(receipt.getHouseNo())
                .feeItemName(receipt.getFeeItemName())
                .period(receipt.getPeriod())
                .amount(receipt.getAmount())
                .amountCn(receipt.getAmountCn())
                .payMethod(receipt.getPayMethod())
                .payMethodLabel(payMethodLabel(receipt.getPayMethod()))
                .payee(receipt.getPayee())
                .payTime(receipt.getPayTime())
                .printCount(receipt.getPrintCount())
                .lastPrintAt(receipt.getLastPrintAt())
                .lastPrintName(receipt.getLastPrintName())
                .createdAt(receipt.getCreatedAt())
                .build();
    }

    public String payMethodLabel(String method) {
        for (PayMethod item : PayMethod.values()) {
            if (item.name().equals(method)) {
                return item.getLabel();
            }
        }
        return method;
    }

    public Map<String, Long> receiptIdMapByPaymentNos(List<String> paymentNos) {
        if (paymentNos == null || paymentNos.isEmpty()) {
            return Map.of();
        }
        return receiptMapper.selectList(new LambdaQueryWrapper<Receipt>()
                        .in(Receipt::getPaymentNo, paymentNos))
                .stream().collect(Collectors.toMap(Receipt::getPaymentNo, Receipt::getId, (a, b) -> a));
    }

    public Map<String, Receipt> mapByPaymentNo(List<String> paymentNos) {
        if (paymentNos == null || paymentNos.isEmpty()) {
            return Map.of();
        }
        return receiptMapper.selectList(new LambdaQueryWrapper<Receipt>()
                        .in(Receipt::getPaymentNo, paymentNos))
                .stream().collect(Collectors.toMap(Receipt::getPaymentNo, Function.identity(), (a, b) -> a));
    }
}
