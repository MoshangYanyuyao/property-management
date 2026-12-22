package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.dto.FeeDtos;
import com.community.property.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FeeController {

    private final FeeService feeService;

    @GetMapping("/fee-items")
    @PreAuthorize("hasAnyAuthority('fee:view','bill:view','bill:self')")
    public ApiResponse<List<FeeDtos.FeeItemView>> feeItems(@RequestParam(required = false) String keyword,
                                                           @RequestParam(required = false) String status) {
        return ApiResponse.ok(feeService.listFeeItems(keyword, status));
    }

    @PostMapping("/fee-items")
    @PreAuthorize("hasAuthority('fee:save')")
    public ApiResponse<Long> createFeeItem(@Valid @RequestBody FeeDtos.FeeItemRequest request) {
        return ApiResponse.ok(feeService.saveFeeItem(request));
    }

    @PutMapping("/fee-items/{id}")
    @PreAuthorize("hasAuthority('fee:save')")
    public ApiResponse<Void> updateFeeItem(@PathVariable Long id, @Valid @RequestBody FeeDtos.FeeItemRequest request) {
        feeService.updateFeeItem(id, request);
        return ApiResponse.ok();
    }

    @GetMapping("/fee-rules")
    @PreAuthorize("hasAuthority('fee:view')")
    public ApiResponse<List<FeeDtos.FeeRuleView>> feeRules(@RequestParam(required = false) Long feeItemId) {
        return ApiResponse.ok(feeService.listRules(feeItemId));
    }

    @PostMapping("/fee-rules")
    @PreAuthorize("hasAuthority('fee:save')")
    public ApiResponse<Long> createFeeRule(@Valid @RequestBody FeeDtos.FeeRuleRequest request) {
        return ApiResponse.ok(feeService.saveRule(request));
    }

    @PutMapping("/fee-rules/{id}")
    @PreAuthorize("hasAuthority('fee:save')")
    public ApiResponse<Void> updateFeeRule(@PathVariable Long id, @Valid @RequestBody FeeDtos.FeeRuleRequest request) {
        feeService.updateRule(id, request);
        return ApiResponse.ok();
    }
}
