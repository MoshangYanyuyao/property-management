package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.RepairDtos;
import com.community.property.service.RepairOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/repair-orders")
@RequiredArgsConstructor
public class RepairOrderController {

    private final RepairOrderService repairOrderService;

    @PostMapping
    @PreAuthorize("hasAnyAuthority('repair:create','repair:self')")
    public ApiResponse<RepairDtos.RepairOrderView> create(@Valid @RequestBody RepairDtos.CreateRequest request) {
        return ApiResponse.ok(repairOrderService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('repair:view','repair:self','repairFee:view')")
    public ApiResponse<PageResult<RepairDtos.RepairOrderView>> page(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String urgency,
            @RequestParam(required = false) String repairType,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Long houseId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(repairOrderService.page(status, urgency, repairType, assigneeId, houseId, keyword,
                start, end, page, size));
    }

    @GetMapping("/workers")
    @PreAuthorize("hasAnyAuthority('repair:view','repairFee:view','repair:assign')")
    public ApiResponse<List<RepairDtos.WorkerView>> workers() {
        return ApiResponse.ok(repairOrderService.workers());
    }

    @GetMapping("/pending-fees")
    @PreAuthorize("hasAuthority('repairFee:view')")
    public ApiResponse<PageResult<RepairDtos.RepairOrderView>> pendingFees(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(repairOrderService.pagePendingFees(keyword, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('repair:view','repair:self','repairFee:view')")
    public ApiResponse<RepairDtos.RepairOrderView> detail(@PathVariable Long id) {
        return ApiResponse.ok(repairOrderService.detail(id));
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('repair:assign')")
    public ApiResponse<RepairDtos.RepairOrderView> assign(@PathVariable Long id,
                                                          @Valid @RequestBody RepairDtos.AssignRequest request) {
        return ApiResponse.ok(repairOrderService.assign(id, request));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyAuthority('repair:status','repair:self')")
    public ApiResponse<RepairDtos.RepairOrderView> changeStatus(@PathVariable Long id,
                                                               @Valid @RequestBody RepairDtos.StatusRequest request) {
        return ApiResponse.ok(repairOrderService.changeStatus(id, request));
    }

    @PostMapping("/{id}/finish")
    @PreAuthorize("hasAnyAuthority('repair:finish','repair:self')")
    public ApiResponse<RepairDtos.RepairOrderView> finish(@PathVariable Long id,
                                                          @RequestBody RepairDtos.FinishRequest request) {
        return ApiResponse.ok(repairOrderService.finish(id, request));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyAuthority('repair:accept','repair:self')")
    public ApiResponse<RepairDtos.RepairOrderView> accept(@PathVariable Long id,
                                                          @Valid @RequestBody RepairDtos.AcceptRequest request) {
        return ApiResponse.ok(repairOrderService.accept(id, request));
    }

    @PostMapping("/{id}/fee")
    @PreAuthorize("hasAuthority('repair:fee')")
    public ApiResponse<RepairDtos.RepairOrderView> confirmFee(@PathVariable Long id,
                                                              @RequestBody(required = false) RepairDtos.FeeConfirmRequest request) {
        return ApiResponse.ok(repairOrderService.confirmFee(id,
                request == null ? new RepairDtos.FeeConfirmRequest(null) : request));
    }
}
