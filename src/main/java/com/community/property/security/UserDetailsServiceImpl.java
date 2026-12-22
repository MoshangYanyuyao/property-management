package com.community.property.security;

import com.community.property.entity.SysUser;
import com.community.property.mapper.SysPermissionMapper;
import com.community.property.mapper.SysRoleMapper;
import com.community.property.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在：" + username);
        }
        return build(user);
    }

    public LoginUser loadById(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getDeleted())) {
            return null;
        }
        return build(user);
    }

    private LoginUser build(SysUser user) {
        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        Set<String> permissions = new HashSet<>(permissionMapper.selectCodesByUserId(user.getId()));
        return LoginUser.builder()
                .id(user.getId())
                .username(user.getUsername())
                .password(user.getPassword())
                .realName(user.getRealName())
                .ownerId(user.getOwnerId())
                .roles(roles)
                .permissions(permissions)
                .enabled("ACTIVE".equals(user.getStatus()))
                .build();
    }
}
