package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.Owner;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OwnerMapper extends BaseMapper<Owner> {

    @Select("SELECT * FROM owner WHERE phone = #{phone} AND deleted = 0 LIMIT 1")
    Owner selectByPhone(@Param("phone") String phone);
}
