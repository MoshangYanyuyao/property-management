package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.PaymentDtos;
import com.community.property.service.ReceiptService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/receipts")
@RequiredArgsConstructor
public class ReceiptController {

    private final ReceiptService receiptService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('receipt:view','receipt:self')")
    public ApiResponse<PageResult<PaymentDtos.ReceiptView>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(receiptService.page(keyword, start, end, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('receipt:view','receipt:self')")
    public ApiResponse<PaymentDtos.ReceiptView> detail(@PathVariable Long id) {
        return ApiResponse.ok(receiptService.get(id));
    }

    @PostMapping("/{id}/reprint")
    @PreAuthorize("hasAuthority('receipt:print')")
    public ApiResponse<PaymentDtos.ReceiptView> reprint(@PathVariable Long id) {
        return ApiResponse.ok(receiptService.reprint(id));
    }
}
