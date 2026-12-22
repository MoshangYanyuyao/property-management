package com.community.property.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.community.property.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Select("SELECT * FROM sys_user WHERE username = #{username} AND deleted = 0 LIMIT 1")
    SysUser selectByUsername(@Param("username") String username);

    @Select("SELECT * FROM sys_user WHERE owner_id = #{ownerId} AND deleted = 0 LIMIT 1")
    SysUser selectByOwnerId(@Param("ownerId") Long ownerId);

    @Select("SELECT * FROM sys_user WHERE wechat_openid = #{openid} AND deleted = 0 LIMIT 1")
    SysUser selectByOpenid(@Param("openid") String openid);

    @Select("""
            SELECT u.id FROM sys_user u
            JOIN sys_user_role ur ON ur.user_id = u.id
            JOIN sys_role r ON r.id = ur.role_id
            WHERE r.code = #{roleCode} AND u.deleted = 0 AND u.status = 'ACTIVE'
            """)
    java.util.List<Long> selectUserIdsByRole(@Param("roleCode") String roleCode);
}
