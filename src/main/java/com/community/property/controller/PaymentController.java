package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.PaymentDtos;
import com.community.property.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/online")
    @PreAuthorize("hasAnyAuthority('payment:online','payment:cash')")
    public ApiResponse<PaymentDtos.OnlinePayResponse> online(@Valid @RequestBody PaymentDtos.OnlinePayRequest request) {
        return ApiResponse.ok(paymentService.createOnlinePayment(request));
    }

    /**
     * 模拟微信支付回调（演示环境不接入真实商户号，回调地址对公网开放）
     */
    @PostMapping("/mock-callback")
    public ApiResponse<PaymentDtos.CallbackResult> mockCallback(@Valid @RequestBody PaymentDtos.MockCallbackRequest request) {
        return ApiResponse.ok(paymentService.handleCallback(request));
    }

    @PostMapping("/cash")
    @PreAuthorize("hasAuthority('payment:cash')")
    public ApiResponse<PaymentDtos.CallbackResult> cash(@Valid @RequestBody PaymentDtos.CashPayRequest request) {
        return ApiResponse.ok(paymentService.cashPay(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('payment:view','bill:self')")
    public ApiResponse<PageResult<PaymentDtos.PaymentView>> page(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(required = false) Long houseId,
            @RequestParam(required = false) String payMethod,
            @RequestParam(required = false) String payStatus,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(paymentService.page(start, end, houseId, payMethod, payStatus, keyword, page, size));
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasAuthority('payment:refund')")
    public ApiResponse<Void> refund(@PathVariable Long id, @Valid @RequestBody PaymentDtos.RefundRequest request) {
        paymentService.refund(id, request);
        return ApiResponse.ok();
    }
}
