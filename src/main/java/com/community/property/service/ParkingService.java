package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.ParkingDtos;
import com.community.property.entity.Community;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.ParkingSpace;
import com.community.property.mapper.CommunityMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.ParkingSpaceMapper;
import com.community.property.security.SecurityUtils;
import com.community.property.util.MaskUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 车位管理：一户一车位，车位号与房屋绑定后回写房屋的车位号
 */
@Service
@RequiredArgsConstructor
public class ParkingService {

    private final ParkingSpaceMapper parkingSpaceMapper;
    private final HouseMapper houseMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final CommunityMapper communityMapper;

    public PageResult<ParkingDtos.ParkingView> page(String keyword, String status, Long houseId, long page, long size) {
        LambdaQueryWrapper<ParkingSpace> wrapper = new LambdaQueryWrapper<ParkingSpace>()
                .eq(StringUtils.hasText(status), ParkingSpace::getStatus, status)
                .eq(houseId != null, ParkingSpace::getHouseId, houseId)
                .like(StringUtils.hasText(keyword), ParkingSpace::getSpaceNo, keyword)
                .orderByAsc(ParkingSpace::getSpaceNo);
        if (SecurityUtils.isOwner()) {
            List<Long> houseIds = ownerHouseMapper.selectActiveByOwnerId(SecurityUtils.currentOwnerId())
                    .stream().map(OwnerHouse::getHouseId).toList();
            if (houseIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(ParkingSpace::getHouseId, houseIds);
        }
        Page<ParkingSpace> result = parkingSpaceMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                toViews(result.getRecords()));
    }

    @Transactional
    public Long save(ParkingDtos.ParkingSaveRequest request) {
        House house = requireHouse(request.houseId());
        ensureSpaceNoUnique(house.getCommunityId(), request.spaceNo(), null);
        ParkingSpace space = new ParkingSpace();
        apply(space, request, house);
        parkingSpaceMapper.insert(space);
        syncHouseParking(house);
        return space.getId();
    }

    @Transactional
    public void update(Long id, ParkingDtos.ParkingSaveRequest request) {
        ParkingSpace space = parkingSpaceMapper.selectById(id);
        if (space == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "车位不存在");
        }
        House house = requireHouse(request.houseId());
        ensureSpaceNoUnique(house.getCommunityId(), request.spaceNo(), id);
        House oldHouse = houseMapper.selectById(space.getHouseId());
        apply(space, request, house);
        parkingSpaceMapper.updateById(space);
        if (oldHouse != null) {
            syncHouseParking(oldHouse);
        }
        if (oldHouse == null || !oldHouse.getId().equals(house.getId())) {
            syncHouseParking(house);
        }
    }

    @Transactional
    public void delete(Long id) {
        ParkingSpace space = parkingSpaceMapper.selectById(id);
        if (space == null) {
            return;
        }
        House house = houseMapper.selectById(space.getHouseId());
        parkingSpaceMapper.deleteById(id);
        if (house != null) {
            syncHouseParking(house);
        }
    }

    private House requireHouse(Long houseId) {
        House house = houseMapper.selectById(houseId);
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        return house;
    }

    private void ensureSpaceNoUnique(Long communityId, String spaceNo, Long excludeId) {
        Long count = parkingSpaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getCommunityId, communityId)
                .eq(ParkingSpace::getSpaceNo, spaceNo)
                .ne(excludeId != null, ParkingSpace::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该小区已存在车位编号：" + spaceNo);
        }
    }


    private void apply(ParkingSpace space, ParkingDtos.ParkingSaveRequest request, House house) {
        space.setCommunityId(house.getCommunityId());
        space.setHouseId(house.getId());
        space.setOwnerId(primaryOwnerId(house.getId()));
        space.setSpaceNo(request.spaceNo().trim().toUpperCase());
        space.setParkingType(StringUtils.hasText(request.parkingType()) ? request.parkingType() : "FIXED");
        space.setMonthlyFee(request.monthlyFee() == null ? BigDecimal.ZERO : request.monthlyFee());
        space.setStatus(StringUtils.hasText(request.status()) ? request.status() : "IN_USE");
        space.setRemark(request.remark());
    }

    private Long primaryOwnerId(Long houseId) {
        List<OwnerHouse> bindings = ownerHouseMapper.selectList(new LambdaQueryWrapper<OwnerHouse>()
                .eq(OwnerHouse::getHouseId, houseId)
                .eq(OwnerHouse::getStatus, "ACTIVE")
                .orderByDesc(OwnerHouse::getPrimaryFlag));
        return bindings.isEmpty() ? null : bindings.get(0).getOwnerId();
    }

    /** 一户可多车位：房屋上的车位号取第一个车位作为主车位展示 */
    private void syncHouseParking(House house) {
        List<ParkingSpace> spaces = parkingSpaceMapper.selectList(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getHouseId, house.getId())
                .orderByAsc(ParkingSpace::getId));
        house.setParkingNo(spaces.isEmpty() ? null : spaces.get(0).getSpaceNo());
        houseMapper.updateById(house);
    }

    private List<ParkingDtos.ParkingView> toViews(List<ParkingSpace> spaces) {
        if (spaces.isEmpty()) {
            return List.of();
        }
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, String> communities = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        Map<Long, Owner> owners = ownerMapper.selectList(null).stream()
                .collect(Collectors.toMap(Owner::getId, Function.identity()));
        return spaces.stream().map(space -> {
            House house = houses.get(space.getHouseId());
            Owner owner = space.getOwnerId() == null ? null : owners.get(space.getOwnerId());
            return ParkingDtos.ParkingView.builder()
                    .id(space.getId())
                    .houseId(space.getHouseId())
                    .houseNo(house == null ? null : house.getHouseNo())
                    .communityName(house == null ? null : communities.get(house.getCommunityId()))
                    .ownerId(space.getOwnerId())
                    .ownerName(owner == null ? null : owner.getName())
                    .ownerPhoneMasked(owner == null ? null : MaskUtils.maskPhone(owner.getPhone()))
                    .spaceNo(space.getSpaceNo())
                    .parkingType(space.getParkingType())
                    .parkingTypeLabel(parkingTypeLabel(space.getParkingType()))
                    .monthlyFee(space.getMonthlyFee())
                    .status(space.getStatus())
                    .statusLabel(statusLabel(space.getStatus()))
                    .remark(space.getRemark())
                    .createdAt(space.getCreatedAt())
                    .build();
        }).toList();
    }

    private String parkingTypeLabel(String type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case "FIXED" -> "固定车位";
            case "TEMP" -> "临停车位";
            case "UNDERGROUND" -> "地下车位";
            case "GROUND" -> "地面车位";
            default -> type;
        };
    }

    private String statusLabel(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "IN_USE" -> "使用中";
            case "IDLE" -> "空闲";
            case "LOCKED" -> "已锁定";
            default -> status;
        };
    }
}
