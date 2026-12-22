package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.dto.StatsDtos;
import com.community.property.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/dashboard/summary")
    @PreAuthorize("hasAnyAuthority('dashboard:view','statistics:view','repair:view')")
    public ApiResponse<StatsDtos.DashboardSummary> dashboard() {
        return ApiResponse.ok(statisticsService.dashboard());
    }

    @GetMapping("/statistics/payment")
    @PreAuthorize("hasAnyAuthority('statistics:view','payment:view')")
    public ApiResponse<StatsDtos.PaymentStatistics> payment(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResponse.ok(statisticsService.paymentStatistics(start, end));
    }

    @GetMapping("/statistics/repair")
    @PreAuthorize("hasAnyAuthority('statistics:view','repair:view')")
    public ApiResponse<StatsDtos.RepairStatistics> repair(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResponse.ok(statisticsService.repairStatistics(start, end));
    }

    @GetMapping("/statistics/reconcile")
    @PreAuthorize("hasAnyAuthority('statistics:view','payment:view')")
    public ApiResponse<StatsDtos.ReconcileReport> reconcile(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResponse.ok(statisticsService.reconcile(start, end));
    }
}
