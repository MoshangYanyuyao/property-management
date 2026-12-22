package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.BillDtos;
import com.community.property.security.SecurityUtils;
import com.community.property.service.BillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.net.URLEncoder;

@RestController
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService billService;

    @PostMapping("/generate")
    @PreAuthorize("hasAuthority('bill:generate')")
    public ApiResponse<BillDtos.GenerateResult> generate(@Valid @RequestBody BillDtos.GenerateRequest request) {
        return ApiResponse.ok(billService.generate(request, false, SecurityUtils.currentUserId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('bill:view','bill:self')")
    public ApiResponse<PageResult<BillDtos.BillView>> page(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) Long houseId,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) Long feeItemId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(billService.pageBills(period, houseId, ownerId, feeItemId, status, keyword,
                start, end, page, size));
    }

    @GetMapping("/arrears")
    @PreAuthorize("hasAuthority('bill:view')")
    public ApiResponse<PageResult<BillDtos.BillView>> arrears(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String period,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(billService.pageArrears(communityId, period, page, size));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('bill:export')")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String period,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false) Long communityId) {
        String csv = billService.exportCsv(period, status, communityId);
        String fileName = "账单明细_" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".csv";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('bill:view','bill:self')")
    public ApiResponse<BillDtos.BillView> detail(@PathVariable Long id) {
        return ApiResponse.ok(billService.getBillDetail(id));
    }

    @PutMapping("/{id}/adjust")
    @PreAuthorize("hasAuthority('bill:adjust')")
    public ApiResponse<Void> adjust(@PathVariable Long id, @RequestBody BillDtos.AdjustRequest request) {
        billService.adjust(id, request);
        return ApiResponse.ok();
    }

    @PostMapping("/{id}/void")
    @PreAuthorize("hasAuthority('bill:void')")
    public ApiResponse<Void> voidBill(@PathVariable Long id, @Valid @RequestBody BillDtos.VoidRequest request) {
        billService.voidBill(id, request.reason());
        return ApiResponse.ok();
    }
}
