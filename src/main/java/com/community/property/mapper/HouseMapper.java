package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.House;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface HouseMapper extends BaseMapper<House> {

    @Select("""
            SELECT h.* FROM house h
            JOIN owner_house oh ON oh.house_id = h.id
            WHERE oh.owner_id = #{ownerId} AND oh.status = 'ACTIVE' AND h.deleted = 0
            ORDER BY oh.primary_flag DESC
            """)
    List<House> selectByOwnerId(@Param("ownerId") Long ownerId);

    @Select("SELECT * FROM house WHERE id = #{id} AND deleted = 0 LIMIT 1")
    House selectByIdIgnoreDeleted(@Param("id") Long id);

    @Select("""
            SELECT * FROM house
            WHERE status <> 'VACANT' AND deleted = 0
              AND (#{communityId} IS NULL OR community_id = #{communityId})
            """)
    List<House> selectBillableHouses(@Param("communityId") Long communityId);
}
