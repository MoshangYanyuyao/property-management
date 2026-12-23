package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.ParkingDtos;
import com.community.property.service.ParkingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parking-spaces")
@RequiredArgsConstructor
public class ParkingController {

    private final ParkingService parkingService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('parking:view','house:view')")
    public ApiResponse<PageResult<ParkingDtos.ParkingView>> page(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long houseId,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(parkingService.page(keyword, status, houseId, page, size));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('parking:save')")
    public ApiResponse<Long> create(@Valid @RequestBody ParkingDtos.ParkingSaveRequest request) {
        return ApiResponse.ok(parkingService.save(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('parking:save')")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody ParkingDtos.ParkingSaveRequest request) {
        parkingService.update(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('parking:save')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        parkingService.delete(id);
        return ApiResponse.ok();
    }
}
