package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.FeeItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FeeItemMapper extends BaseMapper<FeeItem> {

    @Select("SELECT * FROM fee_item WHERE code = #{code} AND deleted = 0 LIMIT 1")
    FeeItem selectByCode(@Param("code") String code);
}
