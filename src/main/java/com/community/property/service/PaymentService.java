package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.PaymentDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.BillAdjustLog;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.Payment;
import com.community.property.entity.Receipt;
import com.community.property.entity.SysUser;
import com.community.property.enums.BillStatus;
import com.community.property.enums.NoticeType;
import com.community.property.enums.PayMethod;
import com.community.property.enums.PayStatus;
import com.community.property.mapper.BillAdjustLogMapper;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.PaymentMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import com.community.property.util.BizNoGenerator;
import com.community.property.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 缴费与核销：模拟线上支付、现金收款、退款与对账口径统一
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentMapper paymentMapper;
    private final BillMapper billMapper;
    private final HouseMapper houseMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final SysUserMapper userMapper;
    private final BillAdjustLogMapper billAdjustLogMapper;
    private final ReceiptService receiptService;
    private final NoticeService noticeService;
    private final BillService billService;

    /**
     * 创建模拟支付订单：不接入真实微信支付，返回模拟支付参数
     */
    @Transactional
    public PaymentDtos.OnlinePayResponse createOnlinePayment(PaymentDtos.OnlinePayRequest request) {
        Bill bill = billMapper.selectById(request.billId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        billService.checkBillScope(bill);
        if (!BillStatus.valueOf(bill.getStatus()).payable()) {
            throw new BusinessException(ErrorCode.BILL_NOT_PAYABLE);
        }
        BigDecimal pending = MoneyUtils.scale(bill.getReceivableAmount().subtract(bill.getPaidAmount()));
        if (pending.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.BILL_ALREADY_PAID);
        }
        if (request.amount().compareTo(pending) > 0) {
            throw new BusinessException(ErrorCode.AMOUNT_NOT_MATCH, "缴费金额不能超过待缴金额 " + pending);
        }

        Payment payment = new Payment();
        payment.setPaymentNo(BizNoGenerator.paymentNo(LocalDateTime.now()));
        payment.setBillId(bill.getId());
        payment.setHouseId(bill.getHouseId());
        payment.setOwnerId(bill.getOwnerId());
        payment.setAmount(MoneyUtils.scale(request.amount()));
        payment.setPayMethod(PayMethod.WECHAT.name());
        payment.setPayStatus(PayStatus.PENDING.name());
        payment.setChannel("MOCK_WECHAT");
        payment.setPayTime(null);
        payment.setRefundedAmount(MoneyUtils.zero());
        payment.setRemark("模拟微信支付，等待回调");
        paymentMapper.insert(payment);

        Map<String, String> payParams = new LinkedHashMap<>();
        payParams.put("appId", "mock_wx_appid_0001");
        payParams.put("timeStamp", String.valueOf(System.currentTimeMillis() / 1000));
        payParams.put("nonceStr", UUID.randomUUID().toString().replace("-", ""));
        payParams.put("package", "prepay_id=mock_" + payment.getPaymentNo());
        payParams.put("signType", "MD5");
        payParams.put("paySign", "MOCK_SIGN_" + payment.getPaymentNo());
        payParams.put("mockCallbackUrl", "/api/payments/mock-callback");

        return PaymentDtos.OnlinePayResponse.builder()
                .paymentNo(payment.getPaymentNo())
                .billNo(bill.getBillNo())
                .amount(payment.getAmount())
                .payParams(payParams)
                .build();
    }

    /**
     * 模拟支付回调：校验流水号、金额、账单状态，具备幂等性，同一笔回调重复发送只核销一次
     */
    @Transactional
    public PaymentDtos.CallbackResult handleCallback(PaymentDtos.MockCallbackRequest request) {
        Payment payment = paymentMapper.selectByPaymentNo(request.paymentNo());
        if (payment == null) {
            throw new BusinessException(ErrorCode.PAYMENT_NOT_FOUND);
        }
        if (PayStatus.SUCCESS.name().equals(payment.getPayStatus())) {
            Receipt receipt = receiptService.mapByPaymentNo(List.of(payment.getPaymentNo()))
                    .get(payment.getPaymentNo());
            Bill bill = billMapper.selectById(payment.getBillId());
            return PaymentDtos.CallbackResult.builder()
                    .paymentNo(payment.getPaymentNo())
                    .payStatus(payment.getPayStatus())
                    .billId(payment.getBillId())
                    .billStatus(bill == null ? null : bill.getStatus())
                    .receiptId(receipt == null ? null : receipt.getId())
                    .idempotent(true)
                    .build();
        }
        if (!MoneyUtils.eq(payment.getAmount(), request.amount())) {
            throw new BusinessException(ErrorCode.AMOUNT_NOT_MATCH, "回调金额与支付订单金额不一致");
        }
        String callbackStatus = StringUtils.hasText(request.status()) ? request.status() : PayStatus.SUCCESS.name();
        if (!PayStatus.SUCCESS.name().equals(callbackStatus)) {
            paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                    .eq(Payment::getId, payment.getId())
                    .ne(Payment::getPayStatus, PayStatus.SUCCESS.name())
                    .set(Payment::getPayStatus, PayStatus.FAILED.name())
                    .set(Payment::getCallbackTime, parseTime(request.callbackTime())));
            return PaymentDtos.CallbackResult.builder()
                    .paymentNo(payment.getPaymentNo())
                    .payStatus(PayStatus.FAILED.name())
                    .billId(payment.getBillId())
                    .idempotent(false)
                    .build();
        }
        return settle(payment, parseTime(request.callbackTime()), true);
    }

    /**
     * 现金收款登记：由物业人员录入，生成唯一流水号与电子收据
     */
    @Transactional
    public PaymentDtos.CallbackResult cashPay(PaymentDtos.CashPayRequest request) {
        Bill bill = billMapper.selectById(request.billId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        if (!BillStatus.valueOf(bill.getStatus()).payable()) {
            throw new BusinessException(ErrorCode.BILL_NOT_PAYABLE);
        }
        BigDecimal pending = MoneyUtils.scale(bill.getReceivableAmount().subtract(bill.getPaidAmount()));
        if (request.amount().compareTo(pending) > 0) {
            throw new BusinessException(ErrorCode.AMOUNT_NOT_MATCH, "实收金额不能超过待缴金额 " + pending);
        }
        LoginUser operator = SecurityUtils.currentUser();
        Payment payment = new Payment();
        payment.setPaymentNo(BizNoGenerator.paymentNo(LocalDateTime.now()));
        payment.setBillId(bill.getId());
        payment.setHouseId(bill.getHouseId());
        payment.setOwnerId(bill.getOwnerId());
        payment.setAmount(MoneyUtils.scale(request.amount()));
        payment.setPayMethod(PayMethod.CASH.name());
        payment.setPayStatus(PayStatus.PENDING.name());
        payment.setChannel("CASH");
        payment.setPayerName(StringUtils.hasText(request.payerName()) ? request.payerName()
                : (bill.getOwnerId() == null ? null : ownerName(bill.getOwnerId())));
        payment.setOperatorId(operator.getId());
        payment.setRefundedAmount(MoneyUtils.zero());
        payment.setRemark(request.remark());
        paymentMapper.insert(payment);

        LocalDateTime payTime = request.payTime() == null ? LocalDateTime.now() : request.payTime();
        return settle(payment, payTime, false);
    }

    /**
     * 核销：支付流水、账单状态、收据、通知在同一事务中更新；账单用乐观锁防止并发重复核销
     */
    private PaymentDtos.CallbackResult settle(Payment payment, LocalDateTime payTime, boolean fromCallback) {
        LocalDateTime time = payTime == null ? LocalDateTime.now() : payTime;
        // 幂等闸门：只有处于非成功状态的流水才能被本次核销
        int gated = paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getId, payment.getId())
                .ne(Payment::getPayStatus, PayStatus.SUCCESS.name())
                .set(Payment::getPayStatus, PayStatus.SUCCESS.name())
                .set(Payment::getPayTime, time)
                .set(Payment::getCallbackTime, fromCallback ? LocalDateTime.now() : payment.getCallbackTime())
                .set(Payment::getUpdatedAt, LocalDateTime.now()));
        if (gated == 0) {
            Payment current = paymentMapper.selectById(payment.getId());
            Receipt receipt = receiptService.mapByPaymentNo(List.of(payment.getPaymentNo()))
                    .get(payment.getPaymentNo());
            Bill bill = billMapper.selectById(payment.getBillId());
            return PaymentDtos.CallbackResult.builder()
                    .paymentNo(payment.getPaymentNo())
                    .payStatus(current == null ? PayStatus.SUCCESS.name() : current.getPayStatus())
                    .billId(payment.getBillId())
                    .billStatus(bill == null ? null : bill.getStatus())
                    .receiptId(receipt == null ? null : receipt.getId())
                    .idempotent(true)
                    .build();
        }

        Bill bill = billMapper.selectById(payment.getBillId());
        if (bill == null) {
            throw new BusinessException(ErrorCode.BILL_NOT_FOUND);
        }
        if (BillStatus.VOID.name().equals(bill.getStatus())) {
            throw new BusinessException(ErrorCode.BILL_VOIDED);
        }
        BigDecimal newPaid = MoneyUtils.scale(bill.getPaidAmount().add(payment.getAmount()));
        if (newPaid.compareTo(bill.getReceivableAmount()) > 0) {
            throw new BusinessException(ErrorCode.AMOUNT_NOT_MATCH, "缴费金额超过待缴金额，请刷新后重试");
        }
        bill.setPaidAmount(newPaid);
        if (newPaid.compareTo(bill.getReceivableAmount()) == 0) {
            bill.setStatus(BillStatus.PAID.name());
        } else if (newPaid.compareTo(BigDecimal.ZERO) > 0) {
            bill.setStatus(BillStatus.PARTIAL.name());
        }
        int rows = billMapper.updateById(bill);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "账单已被其他缴费请求更新，请刷新后重试");
        }

        payment.setPayStatus(PayStatus.SUCCESS.name());
        payment.setPayTime(time);
        if (fromCallback) {
            payment.setCallbackTime(LocalDateTime.now());
        }
        Receipt receipt = receiptService.create(payment, bill);

        notifyPaymentSuccess(bill, payment, receipt);
        return PaymentDtos.CallbackResult.builder()
                .paymentNo(payment.getPaymentNo())
                .payStatus(PayStatus.SUCCESS.name())
                .billId(bill.getId())
                .billStatus(bill.getStatus())
                .receiptId(receipt.getId())
                .idempotent(false)
                .build();
    }

    private void notifyPaymentSuccess(Bill bill, Payment payment, Receipt receipt) {
        if (bill.getOwnerId() == null) {
            return;
        }
        SysUser user = userMapper.selectByOwnerId(bill.getOwnerId());
        if (user == null) {
            return;
        }
        String method = labelOf(payment.getPayMethod());
        noticeService.push(user.getId(), NoticeType.PAYMENT_SUCCESS, "缴费成功",
                String.format("账单 %s 已缴费成功，金额 %.2f 元，收款方式：%s。",
                        bill.getBillNo(), payment.getAmount().doubleValue(), method), bill.getId());
        noticeService.push(user.getId(), NoticeType.RECEIPT_GENERATED, "电子收据已生成",
                "收据编号 " + receipt.getReceiptNo() + "，可在收据页查看或下载。", receipt.getId());
    }

    /**
     * 退款：支持部分退款，退款后账单回到部分缴费或待缴费
     */
    @Transactional
    public void refund(Long paymentId, PaymentDtos.RefundRequest request) {
        Payment payment = paymentMapper.selectById(paymentId);
        if (payment == null) {
            throw new BusinessException(ErrorCode.PAYMENT_NOT_FOUND);
        }
        if (!PayStatus.SUCCESS.name().equals(payment.getPayStatus())
                && !PayStatus.PARTIAL_REFUND.name().equals(payment.getPayStatus())) {
            throw new BusinessException(ErrorCode.PAYMENT_ALREADY_PROCESSED, "只有已成功的缴费流水可以退款");
        }
        BigDecimal refunded = MoneyUtils.nullToZero(payment.getRefundedAmount());
        BigDecimal refundable = MoneyUtils.scale(payment.getAmount().subtract(refunded));
        if (request.amount().compareTo(refundable) > 0) {
            throw new BusinessException(ErrorCode.REFUND_AMOUNT_EXCEEDED, "最多可退 " + refundable + " 元");
        }
        BigDecimal totalRefunded = MoneyUtils.scale(refunded.add(request.amount()));
        payment.setRefundedAmount(totalRefunded);
        payment.setPayStatus(totalRefunded.compareTo(payment.getAmount()) == 0
                ? PayStatus.REFUNDED.name() : PayStatus.PARTIAL_REFUND.name());
        paymentMapper.updateById(payment);

        Bill bill = billMapper.selectById(payment.getBillId());
        if (bill != null) {
            BigDecimal before = bill.getReceivableAmount();
            bill.setPaidAmount(MoneyUtils.scale(bill.getPaidAmount().subtract(request.amount())).max(BigDecimal.ZERO));
            billService.refreshStatus(bill);
            int rows = billMapper.updateById(bill);
            if (rows == 0) {
                throw new BusinessException(ErrorCode.CONFLICT, "账单已被其他操作更新，请刷新后重试");
            }
            BillAdjustLog adjustLog = new BillAdjustLog();
            adjustLog.setBillId(bill.getId());
            adjustLog.setAdjustType("REFUND");
            adjustLog.setBeforeAmount(before);
            adjustLog.setAfterAmount(bill.getReceivableAmount());
            adjustLog.setAdjustAmount(request.amount().negate());
            adjustLog.setReason(StringUtils.hasText(request.reason()) ? request.reason() : "缴费退款");
            adjustLog.setOperatorId(SecurityUtils.currentUserId());
            adjustLog.setOperatorName(SecurityUtils.currentUser().getRealName());
            billAdjustLogMapper.insert(adjustLog);
        }
        log.info("退款完成 paymentNo={} amount={}", payment.getPaymentNo(), request.amount());
    }

    public PageResult<PaymentDtos.PaymentView> page(LocalDate start, LocalDate end, Long houseId,
                                                    String payMethod, String payStatus, String keyword,
                                                    long page, long size) {
        LambdaQueryWrapper<Payment> wrapper = new LambdaQueryWrapper<Payment>()
                .eq(houseId != null, Payment::getHouseId, houseId)
                .eq(StringUtils.hasText(payMethod), Payment::getPayMethod, payMethod)
                .eq(StringUtils.hasText(payStatus), Payment::getPayStatus, payStatus)
                .and(StringUtils.hasText(keyword), w -> w.like(Payment::getPaymentNo, keyword)
                        .or().like(Payment::getPayerName, keyword))
                .ge(start != null, Payment::getPayTime, start == null ? null : start.atStartOfDay())
                .le(end != null, Payment::getPayTime, end == null ? null : end.atTime(23, 59, 59))
                .orderByDesc(Payment::getId);
        if (SecurityUtils.isOwner()) {
            List<Long> houseIds = ownerHouseMapper.selectActiveByOwnerId(SecurityUtils.currentOwnerId())
                    .stream().map(OwnerHouse::getHouseId).toList();
            if (houseIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(Payment::getHouseId, houseIds);
        }
        if (SecurityUtils.isServiceOnly()) {
            wrapper.eq(Payment::getOperatorId, SecurityUtils.currentUserId());
        }
        Page<Payment> result = paymentMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), toViews(result.getRecords()));
    }

    private List<PaymentDtos.PaymentView> toViews(List<Payment> payments) {
        if (payments.isEmpty()) {
            return List.of();
        }
        Map<Long, Bill> bills = billMapper.selectList(new LambdaQueryWrapper<Bill>()
                        .in(Bill::getId, payments.stream().map(Payment::getBillId).toList()))
                .stream().collect(Collectors.toMap(Bill::getId, Function.identity()));
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, Owner> owners = ownerMapper.selectList(null).stream()
                .collect(Collectors.toMap(Owner::getId, Function.identity()));
        Map<Long, SysUser> users = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        Map<String, Long> receiptIds = receiptService.receiptIdMapByPaymentNos(
                payments.stream().map(Payment::getPaymentNo).toList());

        return payments.stream().map(payment -> {
            Bill bill = bills.get(payment.getBillId());
            House house = houses.get(payment.getHouseId());
            Owner owner = payment.getOwnerId() == null ? null : owners.get(payment.getOwnerId());
            SysUser operator = payment.getOperatorId() == null ? null : users.get(payment.getOperatorId());
            return PaymentDtos.PaymentView.builder()
                    .id(payment.getId())
                    .paymentNo(payment.getPaymentNo())
                    .billId(payment.getBillId())
                    .billNo(bill == null ? null : bill.getBillNo())
                    .houseNo(house == null ? null : house.getHouseNo())
                    .ownerName(owner == null ? null : owner.getName())
                    .amount(payment.getAmount())
                    .payMethod(payment.getPayMethod())
                    .payMethodLabel(labelOf(payment.getPayMethod()))
                    .payStatus(payment.getPayStatus())
                    .payStatusLabel(payStatusLabel(payment.getPayStatus()))
                    .payTime(payment.getPayTime())
                    .payerName(payment.getPayerName())
                    .operatorName(operator == null ? null : operator.getRealName())
                    .remark(payment.getRemark())
                    .receiptId(receiptIds.get(payment.getPaymentNo()))
                    .refundedAmount(payment.getRefundedAmount())
                    .createdAt(payment.getCreatedAt())
                    .build();
        }).toList();
    }

    private String labelOf(String method) {
        for (PayMethod item : PayMethod.values()) {
            if (item.name().equals(method)) {
                return item.getLabel();
            }
        }
        return method;
    }

    private String payStatusLabel(String status) {
        for (PayStatus item : PayStatus.values()) {
            if (item.name().equals(status)) {
                return item.getLabel();
            }
        }
        return status;
    }

    private String ownerName(Long ownerId) {
        Owner owner = ownerMapper.selectById(ownerId);
        return owner == null ? null : owner.getName();
    }

    private LocalDateTime parseTime(String value) {
        if (!StringUtils.hasText(value)) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(value.replace(" ", "T"));
        } catch (Exception ex) {
            return LocalDateTime.now();
        }
    }
}
