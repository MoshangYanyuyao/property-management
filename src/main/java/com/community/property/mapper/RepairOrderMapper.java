package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.RepairOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RepairOrderMapper extends BaseMapper<RepairOrder> {

    @Select("SELECT status AS status, COUNT(*) AS cnt FROM repair_order WHERE deleted = 0 GROUP BY status")
    List<Map<String, Object>> countGroupByStatus();

    @Select("SELECT repair_type AS repairType, COUNT(*) AS cnt FROM repair_order WHERE deleted = 0 GROUP BY repair_type")
    List<Map<String, Object>> countGroupByType();
}
