package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.OwnerHouse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OwnerHouseMapper extends BaseMapper<OwnerHouse> {

    @Select("SELECT * FROM owner_house WHERE owner_id = #{ownerId} AND status = 'ACTIVE' ORDER BY primary_flag DESC")
    List<OwnerHouse> selectActiveByOwnerId(@Param("ownerId") Long ownerId);

    @Select("SELECT * FROM owner_house WHERE house_id = #{houseId} AND status = 'ACTIVE'")
    List<OwnerHouse> selectActiveByHouseId(@Param("houseId") Long houseId);

    @Select("SELECT COUNT(*) FROM owner_house WHERE house_id = #{houseId} AND owner_id = #{ownerId} AND status = 'ACTIVE'")
    int countActiveBinding(@Param("houseId") Long houseId, @Param("ownerId") Long ownerId);
}
