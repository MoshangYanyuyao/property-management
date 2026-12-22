package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.dto.FeeDtos;
import com.community.property.entity.Building;
import com.community.property.entity.Community;
import com.community.property.entity.FeeItem;
import com.community.property.entity.FeeRule;
import com.community.property.enums.CalcMode;
import com.community.property.mapper.BuildingMapper;
import com.community.property.mapper.CommunityMapper;
import com.community.property.mapper.FeeItemMapper;
import com.community.property.mapper.FeeRuleMapper;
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
 * 收费项目与计费规则
 */
@Service
@RequiredArgsConstructor
public class FeeService {

    private final FeeItemMapper feeItemMapper;
    private final FeeRuleMapper feeRuleMapper;
    private final CommunityMapper communityMapper;
    private final BuildingMapper buildingMapper;

    public List<FeeDtos.FeeItemView> listFeeItems(String keyword, String status) {
        LambdaQueryWrapper<FeeItem> wrapper = new LambdaQueryWrapper<FeeItem>()
                .eq(StringUtils.hasText(status), FeeItem::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(FeeItem::getName, keyword)
                        .or().like(FeeItem::getCode, keyword))
                .orderByAsc(FeeItem::getId);
        return feeItemMapper.selectList(wrapper).stream().map(this::toView).toList();
    }

    @Transactional
    public Long saveFeeItem(FeeDtos.FeeItemRequest request) {
        if (feeItemMapper.selectByCode(request.code()) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "收费项目编码已存在：" + request.code());
        }
        FeeItem item = new FeeItem();
        applyItem(item, request);
        feeItemMapper.insert(item);
        return item.getId();
    }

    @Transactional
    public void updateFeeItem(Long id, FeeDtos.FeeItemRequest request) {
        FeeItem item = feeItemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException(ErrorCode.FEE_ITEM_NOT_FOUND);
        }
        FeeItem sameCode = feeItemMapper.selectByCode(request.code());
        if (sameCode != null && !sameCode.getId().equals(id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "收费项目编码已存在：" + request.code());
        }
        applyItem(item, request);
        feeItemMapper.updateById(item);
    }

    private void applyItem(FeeItem item, FeeDtos.FeeItemRequest request) {
        item.setCode(request.code());
        item.setName(request.name());
        item.setCalcMode(request.calcMode());
        item.setUnitPrice(request.unitPrice() == null ? BigDecimal.ZERO : request.unitPrice());
        item.setUnit(request.unit());
        item.setCycle(StringUtils.hasText(request.cycle()) ? request.cycle() : "MONTH");
        item.setLadderRule(request.ladderRule());
        item.setLateFeeRate(request.lateFeeRate() == null ? BigDecimal.ZERO : request.lateFeeRate());
        item.setStatus(StringUtils.hasText(request.status()) ? request.status() : "ENABLED");
        item.setRemark(request.remark());
    }

    private FeeDtos.FeeItemView toView(FeeItem item) {
        String label = item.getCalcMode();
        for (CalcMode mode : CalcMode.values()) {
            if (mode.name().equals(item.getCalcMode())) {
                label = mode.getLabel();
            }
        }
        return FeeDtos.FeeItemView.builder()
                .id(item.getId())
                .code(item.getCode())
                .name(item.getName())
                .calcMode(item.getCalcMode())
                .calcModeLabel(label)
                .unitPrice(item.getUnitPrice())
                .unit(item.getUnit())
                .cycle(item.getCycle())
                .ladderRule(item.getLadderRule())
                .lateFeeRate(item.getLateFeeRate())
                .status(item.getStatus())
                .remark(item.getRemark())
                .createdAt(item.getCreatedAt())
                .build();
    }

    public List<FeeDtos.FeeRuleView> listRules(Long feeItemId) {
        List<FeeRule> rules = feeRuleMapper.selectList(new LambdaQueryWrapper<FeeRule>()
                .eq(feeItemId != null, FeeRule::getFeeItemId, feeItemId)
                .orderByAsc(FeeRule::getId));
        Map<Long, FeeItem> items = feeItemMapper.selectList(null).stream()
                .collect(Collectors.toMap(FeeItem::getId, Function.identity()));
        Map<Long, String> communities = communityMapper.selectList(null).stream()
                .collect(Collectors.toMap(Community::getId, Community::getName));
        Map<Long, String> buildings = buildingMapper.selectList(null).stream()
                .collect(Collectors.toMap(Building::getId, Building::getName));
        return rules.stream().map(rule -> FeeDtos.FeeRuleView.builder()
                        .id(rule.getId())
                        .feeItemId(rule.getFeeItemId())
                        .feeItemName(items.containsKey(rule.getFeeItemId()) ? items.get(rule.getFeeItemId()).getName() : null)
                        .communityId(rule.getCommunityId())
                        .communityName(communities.get(rule.getCommunityId()))
                        .buildingId(rule.getBuildingId())
                        .buildingName(buildings.get(rule.getBuildingId()))
                        .calcMode(rule.getCalcMode())
                        .unitPrice(rule.getUnitPrice())
                        .cycle(rule.getCycle())
                        .ladderRule(rule.getLadderRule())
                        .lateFeeRate(rule.getLateFeeRate())
                        .effectiveDate(rule.getEffectiveDate())
                        .status(rule.getStatus())
                        .build())
                .toList();
    }

    @Transactional
    public Long saveRule(FeeDtos.FeeRuleRequest request) {
        FeeRule rule = new FeeRule();
        applyRule(rule, request);
        feeRuleMapper.insert(rule);
        return rule.getId();
    }

    @Transactional
    public void updateRule(Long id, FeeDtos.FeeRuleRequest request) {
        FeeRule rule = feeRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "计费规则不存在");
        }
        applyRule(rule, request);
        feeRuleMapper.updateById(rule);
    }

    private void applyRule(FeeRule rule, FeeDtos.FeeRuleRequest request) {
        rule.setFeeItemId(request.feeItemId());
        rule.setCommunityId(request.communityId());
        rule.setBuildingId(request.buildingId());
        rule.setCalcMode(request.calcMode());
        rule.setUnitPrice(request.unitPrice() == null ? BigDecimal.ZERO : request.unitPrice());
        rule.setCycle(request.cycle());
        rule.setLadderRule(request.ladderRule());
        rule.setLateFeeRate(request.lateFeeRate() == null ? BigDecimal.ZERO : request.lateFeeRate());
        rule.setEffectiveDate(request.effectiveDate());
        rule.setStatus(StringUtils.hasText(request.status()) ? request.status() : "ENABLED");
    }
}
