package com.community.property.service;

import com.community.property.common.BusinessException;
import com.community.property.dto.BillDtos;
import com.community.property.dto.PaymentDtos;
import com.community.property.entity.Bill;
import com.community.property.entity.Payment;
import com.community.property.entity.Receipt;
import com.community.property.enums.BillStatus;
import com.community.property.mapper.BillMapper;
import com.community.property.mapper.PaymentMapper;
import com.community.property.mapper.ReceiptMapper;
import com.community.property.security.LoginUser;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("账单金额、缴费核销与并发幂等测试")
class BillPaymentFlowTest {

    @Autowired
    private BillService billService;
    @Autowired
    private PaymentService paymentService;
    @Autowired
    private ReceiptService receiptService;
    @Autowired
    private BillMapper billMapper;
    @Autowired
    private PaymentMapper paymentMapper;
    @Autowired
    private ReceiptMapper receiptMapper;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void loginAsAdmin() {
        LoginUser admin = LoginUser.builder()
                .id(1L).username("admin").realName("系统管理员").password("x")
                .roles(List.of("ADMIN")).permissions(java.util.Set.of()).enabled(true).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities()));
    }

    private Bill billOf(Long houseId, Long feeItemId, String period) {
        return billMapper.selectOne(new LambdaQueryWrapper<Bill>()
                .eq(Bill::getHouseId, houseId)
                .eq(Bill::getFeeItemId, feeItemId)
                .eq(Bill::getPeriod, period)
                .last("LIMIT 1"));
    }

    @Test
    @DisplayName("重复出账不产生重复账单：第二次全部跳过")
    void shouldGenerateBillsIdempotently() {
        loginAsAdmin();
        String period = "2027-03";
        BillDtos.GenerateResult first = billService.generate(
                new BillDtos.GenerateRequest(period, List.of(1L, 4L), null, null), true, 1L);
        assertThat(first.getGeneratedCount()).isGreaterThan(0);
        assertThat(first.getTotalAmount()).isGreaterThan(BigDecimal.ZERO);

        BillDtos.GenerateResult second = billService.generate(
                new BillDtos.GenerateRequest(period, List.of(1L, 4L), null, null), true, 1L);
        assertThat(second.getGeneratedCount()).isZero();
        assertThat(second.getSkippedCount()).isEqualTo(first.getGeneratedCount());

        Long count = billMapper.selectCount(new LambdaQueryWrapper<Bill>()
                .eq(Bill::getPeriod, period));
        assertThat(count).isEqualTo((long) first.getGeneratedCount());
    }

    @Test
    @DisplayName("按面积计费金额正确，账单明细与主表金额一致")
    void shouldCalculateByAreaAmount() {
        loginAsAdmin();
        String period = "2027-05";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(1L), null, null), true, 1L);
        Bill bill = billOf(1L, 1L, period);
        assertThat(bill).isNotNull();
        // 1栋1单元101 建筑面积 89.50 ㎡ × 1.80 = 161.10
        assertThat(bill.getPrincipalAmount()).isEqualByComparingTo("161.10");
        assertThat(bill.getReceivableAmount()).isEqualByComparingTo("161.10");
        assertThat(bill.getStatus()).isEqualTo(BillStatus.UNPAID.name());

        BillDtos.BillView detail = billService.getBillDetail(bill.getId());
        assertThat(detail.getDetails()).hasSize(1);
        assertThat(detail.getDetails().get(0).getAmount()).isEqualByComparingTo("161.10");
        assertThat(detail.getStatusLabel()).isEqualTo("待缴费");
    }

    @Test
    @DisplayName("线上模拟支付回调幂等：重复回调只核销一次、只生成一张收据")
    void shouldSettleOnlyOnceForRepeatedCallback() {
        loginAsAdmin();
        String period = "2027-06";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(1L), null, null), true, 1L);
        Bill bill = billOf(2L, 1L, period);
        BigDecimal pending = bill.getReceivableAmount();
        assertThat(pending).isEqualByComparingTo("216.00");

        PaymentDtos.OnlinePayResponse online = paymentService.createOnlinePayment(
                new PaymentDtos.OnlinePayRequest(bill.getId(), pending));
        PaymentDtos.MockCallbackRequest callback = new PaymentDtos.MockCallbackRequest(
                online.getPaymentNo(), pending, "SUCCESS", null);

        PaymentDtos.CallbackResult first = paymentService.handleCallback(callback);
        assertThat(first.getPayStatus()).isEqualTo("SUCCESS");
        assertThat(first.isIdempotent()).isFalse();
        assertThat(first.getReceiptId()).isNotNull();

        PaymentDtos.CallbackResult second = paymentService.handleCallback(callback);
        assertThat(second.isIdempotent()).isTrue();
        assertThat(second.getReceiptId()).isEqualTo(first.getReceiptId());

        Bill settled = billMapper.selectById(bill.getId());
        assertThat(settled.getStatus()).isEqualTo(BillStatus.PAID.name());
        assertThat(settled.getPaidAmount()).isEqualByComparingTo(pending);

        Long receiptCount = receiptMapper.selectCount(new LambdaQueryWrapper<Receipt>()
                .eq(Receipt::getPaymentNo, online.getPaymentNo()));
        assertThat(receiptCount).isEqualTo(1L);

        Receipt receipt = receiptMapper.selectByPaymentNo(online.getPaymentNo());
        assertThat(receipt.getAmountCn()).isEqualTo("贰佰壹拾陆元整");
    }

    @Test
    @DisplayName("并发重复回调：只能核销一次，账单金额不重复累加")
    void shouldSettleOnceUnderConcurrentCallbacks() throws Exception {
        loginAsAdmin();
        String period = "2027-07";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(4L), null, null), true, 1L);
        Bill bill = billOf(3L, 4L, period);
        BigDecimal pending = bill.getReceivableAmount();

        PaymentDtos.OnlinePayResponse online = paymentService.createOnlinePayment(
                new PaymentDtos.OnlinePayRequest(bill.getId(), pending));
        PaymentDtos.MockCallbackRequest callback = new PaymentDtos.MockCallbackRequest(
                online.getPaymentNo(), pending, "SUCCESS", null);

        int threads = 6;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(1);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            tasks.add(() -> {
                latch.await();
                try {
                    PaymentDtos.CallbackResult result = paymentService.handleCallback(callback);
                    return !result.isIdempotent();
                } catch (Exception ex) {
                    // 并发下未抢到乐观锁/幂等闸门的请求会被拒绝，属于预期行为
                    return false;
                }
            });
        }
        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> task : tasks) {
            futures.add(pool.submit(task));
        }
        latch.countDown();
        int successCount = 0;
        for (Future<Boolean> future : futures) {
            if (Boolean.TRUE.equals(future.get())) {
                successCount++;
            }
        }
        pool.shutdown();

        assertThat(successCount).isEqualTo(1);
        Bill settled = billMapper.selectById(bill.getId());
        assertThat(settled.getPaidAmount()).isEqualByComparingTo(pending);
        assertThat(settled.getStatus()).isEqualTo(BillStatus.PAID.name());
        Long receipts = receiptMapper.selectCount(new LambdaQueryWrapper<Receipt>()
                .eq(Receipt::getPaymentNo, online.getPaymentNo()));
        assertThat(receipts).isEqualTo(1L);
        Long payments = paymentMapper.selectCount(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getPaymentNo, online.getPaymentNo())
                .eq(Payment::getPayStatus, "SUCCESS"));
        assertThat(payments).isEqualTo(1L);
    }

    @Test
    @DisplayName("部分缴费后账单为部分缴费，补缴后变为已缴费")
    void shouldSupportPartialPayment() {
        loginAsAdmin();
        String period = "2027-08";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(1L), null, null), true, 1L);
        Bill bill = billOf(4L, 1L, period);
        assertThat(bill.getReceivableAmount()).isEqualByComparingTo("243.00");

        PaymentDtos.CallbackResult partial = paymentService.cashPay(
                new PaymentDtos.CashPayRequest(bill.getId(), new BigDecimal("100.00"), null, "王强", "部分缴费"));
        assertThat(partial.getBillStatus()).isEqualTo(BillStatus.PARTIAL.name());

        PaymentDtos.CallbackResult rest = paymentService.cashPay(
                new PaymentDtos.CashPayRequest(bill.getId(), new BigDecimal("143.00"), null, "王强", "补齐余额"));
        assertThat(rest.getBillStatus()).isEqualTo(BillStatus.PAID.name());

        Bill settled = billMapper.selectById(bill.getId());
        assertThat(settled.getPaidAmount()).isEqualByComparingTo("243.00");

        // 超额缴费应被拒绝
        BillDtos.BillView detail = billService.getBillDetail(bill.getId());
        assertThat(detail.getPendingAmount()).isEqualByComparingTo("0.00");
        assertThatThrownBy(() -> paymentService.createOnlinePayment(
                new PaymentDtos.OnlinePayRequest(bill.getId(), BigDecimal.ONE)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("减免调整与作废：账单留痕且金额重算")
    void shouldAdjustAndVoidBill() {
        loginAsAdmin();
        String period = "2027-09";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(1L), null, null), true, 1L);
        Bill bill = billOf(1L, 1L, period);

        billService.adjust(bill.getId(), new BillDtos.AdjustRequest(new BigDecimal("11.10"), BigDecimal.ZERO, "业主申请减免"));
        Bill adjusted = billMapper.selectById(bill.getId());
        assertThat(adjusted.getDiscountAmount()).isEqualByComparingTo("11.10");
        assertThat(adjusted.getReceivableAmount()).isEqualByComparingTo("150.00");

        billService.voidBill(adjusted.getId(), "测试作废");
        Bill voided = billMapper.selectById(adjusted.getId());
        assertThat(voided.getStatus()).isEqualTo(BillStatus.VOID.name());
    }

    @Test
    @DisplayName("导出账单明细内容与数据库一致")
    void shouldExportBills() {
        loginAsAdmin();
        String period = "2027-10";
        billService.generate(new BillDtos.GenerateRequest(period, List.of(1L), null, null), true, 1L);
        Bill bill = billOf(1L, 1L, period);
        String csv = billService.exportCsv(period, null, null);
        assertThat(csv).startsWith("\uFEFF账单编号");
        assertThat(csv).contains(bill.getBillNo());
        assertThat(csv).contains("161.10");
    }
}
