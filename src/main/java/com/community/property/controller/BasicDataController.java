package com.community.property.controller;

import com.community.property.common.ApiResponse;
import com.community.property.common.PageResult;
import com.community.property.dto.HouseDtos;
import com.community.property.service.BasicDataService;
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

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BasicDataController {

    private final BasicDataService basicDataService;

    @GetMapping("/communities")
    public ApiResponse<List<HouseDtos.CommunityView>> communities() {
        return ApiResponse.ok(basicDataService.listCommunities());
    }

    @GetMapping("/buildings")
    public ApiResponse<List<HouseDtos.BuildingView>> buildings(@RequestParam(required = false) Long communityId) {
        return ApiResponse.ok(basicDataService.listBuildings(communityId));
    }

    @GetMapping("/houses")
    @PreAuthorize("hasAnyAuthority('house:view','repair:view')")
    public ApiResponse<PageResult<HouseDtos.HouseView>> houses(
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(basicDataService.pageHouses(communityId, buildingId, keyword, status, page, size));
    }

    @GetMapping("/houses/{id}")
    @PreAuthorize("hasAnyAuthority('house:view','repair:view')")
    public ApiResponse<HouseDtos.HouseView> house(@PathVariable Long id) {
        return ApiResponse.ok(basicDataService.getHouse(id));
    }

    @PostMapping("/houses")
    @PreAuthorize("hasAuthority('house:save')")
    public ApiResponse<Long> createHouse(@Valid @RequestBody HouseDtos.HouseSaveRequest request) {
        return ApiResponse.ok(basicDataService.saveHouse(request));
    }

    @PutMapping("/houses/{id}")
    @PreAuthorize("hasAuthority('house:save')")
    public ApiResponse<Void> updateHouse(@PathVariable Long id, @Valid @RequestBody HouseDtos.HouseSaveRequest request) {
        basicDataService.updateHouse(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/houses/{id}")
    @PreAuthorize("hasAuthority('house:delete')")
    public ApiResponse<Void> deleteHouse(@PathVariable Long id) {
        basicDataService.deleteHouse(id);
        return ApiResponse.ok();
    }

    @GetMapping("/owners")
    @PreAuthorize("hasAuthority('owner:view')")
    public ApiResponse<PageResult<HouseDtos.OwnerView>> owners(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return ApiResponse.ok(basicDataService.pageOwners(keyword, page, size));
    }

    @PostMapping("/owners")
    @PreAuthorize("hasAuthority('owner:save')")
    public ApiResponse<Long> createOwner(@Valid @RequestBody HouseDtos.OwnerSaveRequest request) {
        return ApiResponse.ok(basicDataService.saveOwner(request));
    }

    @PutMapping("/owners/{id}")
    @PreAuthorize("hasAuthority('owner:save')")
    public ApiResponse<Void> updateOwner(@PathVariable Long id, @Valid @RequestBody HouseDtos.OwnerSaveRequest request) {
        basicDataService.updateOwner(id, request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/owners/{id}")
    @PreAuthorize("hasAuthority('owner:save')")
    public ApiResponse<Void> deleteOwner(@PathVariable Long id) {
        basicDataService.deleteOwner(id);
        return ApiResponse.ok();
    }

    @PostMapping("/owners/bind")
    @PreAuthorize("hasAuthority('owner:bind')")
    public ApiResponse<Void> bindHouse(@Valid @RequestBody HouseDtos.BindRequest request) {
        basicDataService.bindHouse(request);
        return ApiResponse.ok();
    }

    @DeleteMapping("/owners/{ownerId}/houses/{houseId}")
    @PreAuthorize("hasAuthority('owner:bind')")
    public ApiResponse<Void> unbindHouse(@PathVariable Long ownerId, @PathVariable Long houseId) {
        basicDataService.unbindHouse(ownerId, houseId);
        return ApiResponse.ok();
    }

    @GetMapping("/owners/{ownerId}/houses")
    @PreAuthorize("hasAnyAuthority('owner:view','bill:self')")
    public ApiResponse<List<HouseDtos.OwnerHouseBrief>> ownerHouses(@PathVariable Long ownerId) {
        return ApiResponse.ok(basicDataService.housesOfOwner(ownerId));
    }

    /**
     * 业主端：当前登录业主名下的房屋
     */
    @GetMapping("/owners/mine/houses")
    public ApiResponse<List<HouseDtos.OwnerHouseBrief>> myHouses() {
        Long ownerId = com.community.property.security.SecurityUtils.currentUser().getOwnerId();
        if (ownerId == null) {
            return ApiResponse.ok(List.of());
        }
        return ApiResponse.ok(basicDataService.housesOfOwner(ownerId));
    }

    /**
     * 业主端：自助绑定房屋
     */
    @PostMapping("/owners/self-bind")
    public ApiResponse<Void> selfBind(@Valid @RequestBody HouseDtos.SelfBindRequest request) {
        basicDataService.selfBind(request);
        return ApiResponse.ok();
    }
}
