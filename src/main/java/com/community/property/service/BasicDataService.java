package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.HouseDtos;
import com.community.property.entity.Building;
import com.community.property.entity.Community;
import com.community.property.entity.House;
import com.community.property.entity.Owner;
import com.community.property.entity.OwnerHouse;
import com.community.property.entity.ParkingSpace;
import com.community.property.entity.SysUser;
import com.community.property.enums.HouseStatus;
import com.community.property.mapper.BuildingMapper;
import com.community.property.mapper.CommunityMapper;
import com.community.property.mapper.HouseMapper;
import com.community.property.mapper.OwnerHouseMapper;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.ParkingSpaceMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import com.community.property.util.HouseCodeUtils;
import com.community.property.util.MaskUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 基础资料：小区、楼栋、房屋、业主以及房屋绑定关系
 */
@Service
@RequiredArgsConstructor
public class BasicDataService {

    private final CommunityMapper communityMapper;
    private final BuildingMapper buildingMapper;
    private final HouseMapper houseMapper;
    private final OwnerMapper ownerMapper;
    private final OwnerHouseMapper ownerHouseMapper;
    private final SysUserMapper userMapper;
    private final ParkingSpaceMapper parkingSpaceMapper;

    @Value("${property.community.code:YGHY}")
    private String communityCode;

    public List<HouseDtos.CommunityView> listCommunities() {
        return communityMapper.selectList(new LambdaQueryWrapper<Community>().orderByAsc(Community::getId))
                .stream()
                .map(item -> HouseDtos.CommunityView.builder()
                        .id(item.getId()).name(item.getName()).address(item.getAddress()).build())
                .toList();
    }

    public List<HouseDtos.BuildingView> listBuildings(Long communityId) {
        return buildingMapper.selectList(new LambdaQueryWrapper<Building>()
                        .eq(communityId != null, Building::getCommunityId, communityId)
                        .orderByAsc(Building::getId))
                .stream()
                .map(item -> HouseDtos.BuildingView.builder()
                        .id(item.getId()).communityId(item.getCommunityId()).name(item.getName()).build())
                .toList();
    }

    public PageResult<HouseDtos.HouseView> pageHouses(Long communityId, Long buildingId, String keyword,
                                                      String status, long page, long size) {
        LambdaQueryWrapper<House> wrapper = new LambdaQueryWrapper<House>()
                .eq(communityId != null, House::getCommunityId, communityId)
                .eq(buildingId != null, House::getBuildingId, buildingId)
                .eq(StringUtils.hasText(status), House::getStatus, status)
                .like(StringUtils.hasText(keyword), House::getHouseNo, keyword)
                .orderByAsc(House::getBuildingId)
                .orderByAsc(House::getHouseNo);
        if (SecurityUtils.isOwner()) {
            List<Long> houseIds = ownerHouseMapper.selectActiveByOwnerId(SecurityUtils.currentOwnerId())
                    .stream().map(OwnerHouse::getHouseId).toList();
            if (houseIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(House::getId, houseIds);
        }
        Page<House> result = houseMapper.selectPage(Page.of(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), toHouseViews(result.getRecords()));
    }

    public HouseDtos.HouseView getHouse(Long id) {
        House house = houseMapper.selectById(id);
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        HouseDtos.HouseView view = toHouseViews(List.of(house)).get(0);
        view.setOwners(ownersOfHouse(id));
        return view;
    }

    @Transactional
    public Long saveHouse(HouseDtos.HouseSaveRequest request) {
        HouseDtos.HouseSaveRequest normalized = normalizeHouse(request, null);
        ensureHouseNoUnique(normalized.communityId(), normalized.houseNo(), null);
        House house = new House();
        applyHouse(house, normalized);
        houseMapper.insert(house);
        syncPrimaryParking(house, null);
        return house.getId();
    }

    @Transactional
    public void updateHouse(Long id, HouseDtos.HouseSaveRequest request) {
        House house = houseMapper.selectById(id);
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        HouseDtos.HouseSaveRequest normalized = normalizeHouse(request, house);
        ensureHouseNoUnique(normalized.communityId(), normalized.houseNo(), id);
        String oldParkingNo = house.getParkingNo();
        applyHouse(house, normalized);
        houseMapper.updateById(house);
        syncPrimaryParking(house, oldParkingNo);
    }

    /** 房屋的主车位同步到车位管理：新建或改号，保证两边车位号一致 */
    private void syncPrimaryParking(House house, String oldParkingNo) {
        String parkingNo = house.getParkingNo();
        if (!StringUtils.hasText(parkingNo)) {
            return;
        }
        List<ParkingSpace> spaces = parkingSpaceMapper.selectList(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getHouseId, house.getId()));
        ParkingSpace target = spaces.stream()
                .filter(item -> item.getSpaceNo() != null && item.getSpaceNo().equals(oldParkingNo))
                .findFirst()
                .orElseGet(() -> spaces.stream()
                        .filter(item -> item.getSpaceNo() != null && item.getSpaceNo().equals(parkingNo))
                        .findFirst()
                        .orElse(null));
        if (target != null) {
            if (!parkingNo.equals(target.getSpaceNo())) {
                ensureParkingNoUnique(house.getCommunityId(), parkingNo, target.getId());
                target.setSpaceNo(parkingNo);
                parkingSpaceMapper.updateById(target);
            }
            return;
        }
        ensureParkingNoUnique(house.getCommunityId(), parkingNo, null);
        ParkingSpace space = new ParkingSpace();
        space.setCommunityId(house.getCommunityId());
        space.setHouseId(house.getId());
        space.setOwnerId(findPrimaryOwnerId(house.getId()));
        space.setSpaceNo(parkingNo);
        space.setParkingType("FIXED");
        space.setMonthlyFee(BigDecimal.ZERO);
        space.setStatus("IDLE");
        space.setRemark("房屋登记时自动创建");
        parkingSpaceMapper.insert(space);
    }

    private void ensureParkingNoUnique(Long communityId, String parkingNo, Long excludeId) {
        Long count = parkingSpaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getCommunityId, communityId)
                .eq(ParkingSpace::getSpaceNo, parkingNo)
                .ne(excludeId != null, ParkingSpace::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "车位号 " + parkingNo + " 已被占用，请在车位管理中查看");
        }
    }

    /**
     * 小区信息锁定（单小区部署不可修改）；房屋编号按 YGHY-001-1201 规则解析出楼栋与楼层
     */
    private HouseDtos.HouseSaveRequest normalizeHouse(HouseDtos.HouseSaveRequest request, House existing) {
        String houseNo = request.houseNo() == null ? "" : request.houseNo().trim().toUpperCase();
        HouseCodeUtils.Parsed parsed = HouseCodeUtils.parse(houseNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.PARAM_ERROR, HouseCodeUtils.rule(communityCode)));

        Long communityId = existing != null ? existing.getCommunityId() : request.communityId();
        if (communityId == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "未找到所属小区，请先初始化小区数据");
        }
        if (!StringUtils.hasText(request.unitNo())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请填写单元，例如 1");
        }
        if (!StringUtils.hasText(request.houseType())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请选择户型，例如 三室两厅");
        }
        String parkingNo = StringUtils.hasText(request.parkingNo()) ? request.parkingNo().trim().toUpperCase() : null;
        if (parkingNo == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "请填写车位号，保存后会自动登记到车位管理");
        }

        Building building = resolveBuilding(communityId, parsed.buildingNo());
        String roomNo = StringUtils.hasText(request.roomNo()) ? request.roomNo().trim() : parsed.roomNo();
        return new HouseDtos.HouseSaveRequest(communityId, building.getId(), houseNo,
                request.unitNo().trim(), parsed.floorNo(), roomNo, request.area(),
                request.houseType(), request.status(), parkingNo);
    }

    private Building resolveBuilding(Long communityId, int buildingNo) {
        List<Building> buildings = buildingMapper.selectList(new LambdaQueryWrapper<Building>()
                .eq(Building::getCommunityId, communityId)
                .orderByAsc(Building::getId));
        String expected = buildingNo + "栋";
        for (Building building : buildings) {
            String name = building.getName() == null ? "" : building.getName().trim();
            if (name.equals(expected) || name.equals(communityId + expected) || name.startsWith(expected)) {
                return building;
            }
        }
        if (buildingNo >= 1 && buildingNo <= buildings.size()) {
            return buildings.get(buildingNo - 1);
        }
        String available = buildings.stream().map(Building::getName)
                .filter(StringUtils::hasText).collect(Collectors.joining("、"));
        throw new BusinessException(ErrorCode.PARAM_ERROR,
                "楼栋号 " + buildingNo + " 未匹配到楼栋，当前小区仅有：" + available + "；请先在楼栋资料中维护 " + expected);
    }

    @Transactional
    public void deleteHouse(Long id) {
        House house = houseMapper.selectById(id);
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        houseMapper.deleteById(id);
    }

    private void applyHouse(House house, HouseDtos.HouseSaveRequest request) {
        house.setCommunityId(request.communityId());
        house.setBuildingId(request.buildingId());
        house.setHouseNo(request.houseNo());
        house.setUnitNo(request.unitNo());
        house.setFloorNo(request.floorNo());
        house.setRoomNo(request.roomNo());
        house.setArea(request.area());
        house.setHouseType(request.houseType());
        house.setStatus(StringUtils.hasText(request.status()) ? request.status() : HouseStatus.OCCUPIED.name());
        house.setParkingNo(request.parkingNo());
    }

    private Long findPrimaryOwnerId(Long houseId) {
        List<OwnerHouse> bindings = ownerHouseMapper.selectList(new LambdaQueryWrapper<OwnerHouse>()
                .eq(OwnerHouse::getHouseId, houseId)
                .eq(OwnerHouse::getStatus, "ACTIVE")
                .orderByDesc(OwnerHouse::getPrimaryFlag));
        return bindings.isEmpty() ? null : bindings.get(0).getOwnerId();
    }

    @Transactional
    public void deleteOwner(Long id) {
        Owner owner = ownerMapper.selectById(id);
        if (owner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "业主不存在");
        }
        ownerHouseMapper.delete(new LambdaQueryWrapper<OwnerHouse>().eq(OwnerHouse::getOwnerId, id));
        List<ParkingSpace> spaces = parkingSpaceMapper.selectList(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getOwnerId, id));
        for (ParkingSpace space : spaces) {
            space.setOwnerId(null);
            parkingSpaceMapper.updateById(space);
        }
        ownerMapper.deleteById(id);
    }

    private void ensureHouseNoUnique(Long communityId, String houseNo, Long excludeId) {
        Long count = houseMapper.selectCount(new LambdaQueryWrapper<House>()
                .eq(House::getCommunityId, communityId)
                .eq(House::getHouseNo, houseNo)
                .ne(excludeId != null, House::getId, excludeId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该小区已存在房号：" + houseNo);
        }
    }

    private List<HouseDtos.HouseView> toHouseViews(List<House> houses) {
        if (houses.isEmpty()) {
            return List.of();
        }
        boolean canSeePhone = SecurityUtils.hasRole("ADMIN");
        Map<Long, String> communityNames = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        Map<Long, String> buildingNames = buildingMapper.selectList(null).stream()
                .collect(Collectors.toMap(Building::getId, Building::getName));
        Map<Long, List<OwnerHouse>> ownerMap = ownerHouseMapper
                .selectList(new LambdaQueryWrapper<OwnerHouse>()
                        .in(OwnerHouse::getHouseId, houses.stream().map(House::getId).toList())
                        .eq(OwnerHouse::getStatus, "ACTIVE"))
                .stream()
                .collect(Collectors.groupingBy(OwnerHouse::getHouseId));
        Map<Long, Owner> owners = ownerMapper.selectList(null).stream()
                .collect(Collectors.toMap(Owner::getId, Function.identity()));
        Map<Long, Long> parkingCounts = parkingSpaceMapper.selectList(new LambdaQueryWrapper<ParkingSpace>()
                        .in(ParkingSpace::getHouseId, houses.stream().map(House::getId).toList()))
                .stream()
                .collect(Collectors.groupingBy(ParkingSpace::getHouseId, Collectors.counting()));

        return houses.stream().map(house -> {
            List<HouseDtos.OwnerBrief> briefs = ownerMap.getOrDefault(house.getId(), List.of()).stream()
                    .map(binding -> {
                        Owner owner = owners.get(binding.getOwnerId());
                        return HouseDtos.OwnerBrief.builder()
                                .ownerId(binding.getOwnerId())
                                .ownerName(owner == null ? null : owner.getName())
                                .phone(canSeePhone && owner != null ? owner.getPhone() : null)
                                .maskedPhone(owner == null ? null : MaskUtils.maskPhone(owner.getPhone()))
                                .relation(binding.getRelation())
                                .primaryFlag(binding.getPrimaryFlag())
                                .status(binding.getStatus())
                                .build();
                    })
                    .toList();
            String ownerNames = briefs.stream().map(HouseDtos.OwnerBrief::getOwnerName)
                    .filter(StringUtils::hasText).collect(Collectors.joining("、"));
            return HouseDtos.HouseView.builder()
                    .id(house.getId())
                    .communityId(house.getCommunityId())
                    .communityName(communityNames.get(house.getCommunityId()))
                    .buildingId(house.getBuildingId())
                    .buildingName(buildingNames.get(house.getBuildingId()))
                    .houseNo(house.getHouseNo())
                    .unitNo(house.getUnitNo())
                    .floorNo(house.getFloorNo())
                    .roomNo(house.getRoomNo())
                    .area(house.getArea())
                    .houseType(house.getHouseType())
                    .status(house.getStatus())
                    .statusLabel(statusLabel(house.getStatus()))
                    .parkingNo(house.getParkingNo())
                    .parkingCount(parkingCounts.getOrDefault(house.getId(), 0L))
                    .ownerNames(ownerNames)
                    .owners(briefs)
                    .build();
        }).toList();
    }

    private String statusLabel(String status) {
        for (HouseStatus item : HouseStatus.values()) {
            if (item.name().equals(status)) {
                return item.getLabel();
            }
        }
        return status;
    }

    private List<HouseDtos.OwnerBrief> ownersOfHouse(Long houseId) {
        return ownerHouseMapper.selectActiveByHouseId(houseId).stream()
                .map(binding -> {
                    Owner owner = ownerMapper.selectById(binding.getOwnerId());
                    return HouseDtos.OwnerBrief.builder()
                            .ownerId(binding.getOwnerId())
                            .ownerName(owner == null ? null : owner.getName())
                            .phone(owner == null ? null : MaskUtils.maskPhone(owner.getPhone()))
                            .relation(binding.getRelation())
                            .primaryFlag(binding.getPrimaryFlag())
                            .status(binding.getStatus())
                            .build();
                })
                .toList();
    }

    // ---------------- 业主 ----------------

    public PageResult<HouseDtos.OwnerView> pageOwners(String keyword, long page, long size) {
        LambdaQueryWrapper<Owner> wrapper = new LambdaQueryWrapper<Owner>()
                .and(StringUtils.hasText(keyword), w -> w.like(Owner::getName, keyword).or().like(Owner::getPhone, keyword))
                .orderByDesc(Owner::getId);
        Page<Owner> result = ownerMapper.selectPage(Page.of(page, size), wrapper);

        List<Long> ownerIds = result.getRecords().stream().map(Owner::getId).toList();
        Map<Long, List<OwnerHouse>> bindings = ownerIds.isEmpty() ? Map.of()
                : ownerHouseMapper.selectList(new LambdaQueryWrapper<OwnerHouse>()
                        .in(OwnerHouse::getOwnerId, ownerIds)
                        .eq(OwnerHouse::getStatus, "ACTIVE"))
                .stream().collect(Collectors.groupingBy(OwnerHouse::getOwnerId));
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, String> communityNames = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));

        List<HouseDtos.OwnerView> views = result.getRecords().stream().map(owner -> {
            List<HouseDtos.OwnerHouseBrief> briefs = new ArrayList<>();
            for (OwnerHouse binding : bindings.getOrDefault(owner.getId(), List.of())) {
                House house = houses.get(binding.getHouseId());
                if (house == null) {
                    continue;
                }
                briefs.add(HouseDtos.OwnerHouseBrief.builder()
                        .houseId(house.getId())
                        .houseNo(house.getHouseNo())
                        .communityName(communityNames.get(house.getCommunityId()))
                        .area(house.getArea())
                        .relation(binding.getRelation())
                        .primaryFlag(binding.getPrimaryFlag())
                        .status(binding.getStatus())
                        .build());
            }
            return HouseDtos.OwnerView.builder()
                    .id(owner.getId())
                    .name(owner.getName())
                    .phone(owner.getPhone())
                    .maskedPhone(MaskUtils.maskPhone(owner.getPhone()))
                    .idCardMasked(MaskUtils.maskIdCard(owner.getIdCard()))
                    .remark(owner.getRemark())
                    .houseCount(briefs.size())
                    .houses(briefs)
                    .createdAt(owner.getCreatedAt())
                    .build();
        }).toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), views);
    }

    public Long saveOwner(HouseDtos.OwnerSaveRequest request) {
        if (ownerMapper.selectByPhone(request.phone()) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "该手机号已存在业主档案");
        }
        Owner owner = new Owner();
        owner.setName(request.name());
        owner.setPhone(request.phone());
        owner.setIdCard(request.idCard());
        owner.setRemark(request.remark());
        ownerMapper.insert(owner);
        return owner.getId();
    }

    public void updateOwner(Long id, HouseDtos.OwnerSaveRequest request) {
        Owner owner = ownerMapper.selectById(id);
        if (owner == null) {
            throw new BusinessException(ErrorCode.OWNER_NOT_FOUND);
        }
        Owner samePhone = ownerMapper.selectByPhone(request.phone());
        if (samePhone != null && !samePhone.getId().equals(id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "该手机号已被其他业主使用");
        }
        owner.setName(request.name());
        owner.setPhone(request.phone());
        owner.setIdCard(request.idCard());
        owner.setRemark(request.remark());
        ownerMapper.updateById(owner);
    }

    @Transactional
    public void bindHouse(HouseDtos.BindRequest request) {
        Owner owner = ownerMapper.selectById(request.ownerId());
        if (owner == null) {
            throw new BusinessException(ErrorCode.OWNER_NOT_FOUND);
        }
        House house = houseMapper.selectById(request.houseId());
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        if (ownerHouseMapper.countActiveBinding(request.houseId(), request.ownerId()) > 0) {
            throw new BusinessException(ErrorCode.HOUSE_ALREADY_BOUND, "该业主已绑定此房屋");
        }
        int primaryFlag = request.primaryFlag() == null ? 0 : request.primaryFlag();
        if (primaryFlag == 1) {
            clearPrimary(request.houseId());
        }
        OwnerHouse binding = new OwnerHouse();
        binding.setOwnerId(request.ownerId());
        binding.setHouseId(request.houseId());
        binding.setRelation(StringUtils.hasText(request.relation()) ? request.relation() : "OWNER");
        binding.setPrimaryFlag(primaryFlag);
        binding.setStatus("ACTIVE");
        binding.setBindTime(LocalDateTime.now());
        binding.setOperatorId(SecurityUtils.currentUserId());
        ownerHouseMapper.insert(binding);
    }

    private void clearPrimary(Long houseId) {
        ownerHouseMapper.selectActiveByHouseId(houseId).forEach(binding -> {
            if (Integer.valueOf(1).equals(binding.getPrimaryFlag())) {
                binding.setPrimaryFlag(0);
                ownerHouseMapper.updateById(binding);
            }
        });
    }

    @Transactional
    public void unbindHouse(Long ownerId, Long houseId) {
        List<OwnerHouse> bindings = ownerHouseMapper.selectActiveByHouseId(houseId).stream()
                .filter(item -> item.getOwnerId().equals(ownerId))
                .toList();
        if (bindings.isEmpty()) {
            throw new BusinessException(ErrorCode.BINDING_NOT_FOUND);
        }
        for (OwnerHouse binding : bindings) {
            binding.setStatus("UNBOUND");
            binding.setUnbindTime(LocalDateTime.now());
            binding.setOperatorId(SecurityUtils.currentUserId());
            ownerHouseMapper.updateById(binding);
        }
    }

    public List<HouseDtos.OwnerHouseBrief> housesOfOwner(Long ownerId) {
        LoginUser loginUser = SecurityUtils.currentUser();
        if (loginUser.hasRole("OWNER") && !ownerId.equals(loginUser.getOwnerId())) {
            throw new BusinessException(ErrorCode.DATA_SCOPE_DENIED);
        }
        Map<Long, House> houses = houseMapper.selectList(null).stream()
                .collect(Collectors.toMap(House::getId, Function.identity()));
        Map<Long, String> communityNames = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        return ownerHouseMapper.selectActiveByOwnerId(ownerId).stream()
                .map(binding -> {
                    House house = houses.get(binding.getHouseId());
                    if (house == null) {
                        return null;
                    }
                    return HouseDtos.OwnerHouseBrief.builder()
                            .houseId(house.getId())
                            .houseNo(house.getHouseNo())
                            .communityName(communityNames.get(house.getCommunityId()))
                            .area(house.getArea())
                            .relation(binding.getRelation())
                            .primaryFlag(binding.getPrimaryFlag())
                            .status(binding.getStatus())
                            .build();
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    /**
     * 业主在小程序内自助绑定房屋：校验姓名 + 手机号与物业登记一致
     */
    @Transactional
    public void selfBind(HouseDtos.SelfBindRequest request) {
        LoginUser loginUser = SecurityUtils.currentUser();
        Owner owner = ownerMapper.selectByPhone(request.phone());
        if (owner == null || !owner.getName().equals(request.name())) {
            throw new BusinessException(ErrorCode.OWNER_NOT_FOUND, "业主姓名与手机号不匹配，请联系物业核实");
        }
        House house = houseMapper.selectOne(new LambdaQueryWrapper<House>()
                .eq(House::getHouseNo, request.houseNo())
                .last("LIMIT 1"));
        if (house == null) {
            throw new BusinessException(ErrorCode.HOUSE_NOT_FOUND);
        }
        if (ownerHouseMapper.countActiveBinding(house.getId(), owner.getId()) == 0) {
            List<OwnerHouse> active = ownerHouseMapper.selectActiveByHouseId(house.getId());
            if (!active.isEmpty() && !active.get(0).getOwnerId().equals(owner.getId())) {
                throw new BusinessException(ErrorCode.HOUSE_ALREADY_BOUND, "该房屋已被其他业主绑定，请联系物业");
            }
            OwnerHouse binding = new OwnerHouse();
            binding.setOwnerId(owner.getId());
            binding.setHouseId(house.getId());
            binding.setRelation("OWNER");
            binding.setPrimaryFlag(active.isEmpty() ? 1 : 0);
            binding.setStatus("ACTIVE");
            binding.setBindTime(LocalDateTime.now());
            binding.setOperatorId(loginUser.getId());
            ownerHouseMapper.insert(binding);
        }
        SysUser user = userMapper.selectById(loginUser.getId());
        if (user != null && user.getOwnerId() == null) {
            user.setOwnerId(owner.getId());
            userMapper.updateById(user);
        }
    }
}
