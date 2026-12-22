package com.community.property.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.common.PageResult;
import com.community.property.dto.UserDtos;
import com.community.property.entity.SysPermission;
import com.community.property.entity.SysRole;
import com.community.property.entity.SysRolePermission;
import com.community.property.entity.SysUser;
import com.community.property.entity.SysUserRole;
import com.community.property.mapper.SysPermissionMapper;
import com.community.property.mapper.SysRoleMapper;
import com.community.property.mapper.SysRolePermissionMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.mapper.SysUserRoleMapper;
import com.community.property.util.MaskUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户、角色与权限点管理
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final PasswordEncoder passwordEncoder;

    public PageResult<UserDtos.UserView> pageUsers(String keyword, String roleCode, long page, long size) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .and(StringUtils.hasText(keyword), w -> w.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getRealName, keyword)
                        .or().like(SysUser::getPhone, keyword))
                .orderByAsc(SysUser::getId);
        if (StringUtils.hasText(roleCode)) {
            SysRole role = roleMapper.selectByCode(roleCode);
            if (role == null) {
                return PageResult.of(0, page, size, List.of());
            }
            List<Long> userIds = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getRoleId, role.getId()))
                    .stream().map(SysUserRole::getUserId).toList();
            if (userIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
            wrapper.in(SysUser::getId, userIds);
        }
        Page<SysUser> result = userMapper.selectPage(Page.of(page, size), wrapper);
        Map<Long, List<String>> roles = userRoleMapper.selectList(null).stream()
                .collect(Collectors.groupingBy(SysUserRole::getUserId,
                        Collectors.mapping(item -> item.getRoleId().toString(), Collectors.toList())));
        Map<Long, SysRole> roleMap = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, item -> item));
        List<UserDtos.UserView> views = result.getRecords().stream().map(user -> {
            List<String> roleCodes = roleMapper.selectRoleCodesByUserId(user.getId());
            String roleNames = roles.getOrDefault(user.getId(), List.of()).stream()
                    .map(id -> roleMap.get(Long.valueOf(id)))
                    .filter(java.util.Objects::nonNull)
                    .map(SysRole::getName)
                    .collect(Collectors.joining("、"));
            return UserDtos.UserView.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .realName(user.getRealName())
                    .phone(user.getPhone())
                    .maskedPhone(MaskUtils.maskPhone(user.getPhone()))
                    .status(user.getStatus())
                    .ownerId(user.getOwnerId())
                    .roleCodes(roleCodes)
                    .roleNames(roleNames)
                    .externalFlag(user.getExternalFlag())
                    .remark(user.getRemark())
                    .lastLoginAt(user.getLastLoginAt())
                    .createdAt(user.getCreatedAt())
                    .build();
        }).toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), views);
    }

    @Transactional
    public Long saveUser(UserDtos.UserSaveRequest request) {
        if (userMapper.selectByUsername(request.username()) != null) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在：" + request.username());
        }
        SysUser user = new SysUser();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(
                StringUtils.hasText(request.password()) ? request.password() : "123456"));
        applyUser(user, request);
        userMapper.insert(user);
        assignRoles(user.getId(), request.roleCodes());
        return user.getId();
    }

    @Transactional
    public void updateUser(Long id, UserDtos.UserSaveRequest request) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        SysUser sameName = userMapper.selectByUsername(request.username());
        if (sameName != null && !sameName.getId().equals(id)) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在：" + request.username());
        }
        user.setUsername(request.username());
        if (StringUtils.hasText(request.password())) {
            user.setPassword(passwordEncoder.encode(request.password()));
        }
        applyUser(user, request);
        userMapper.updateById(user);
        if (request.roleCodes() != null) {
            assignRoles(id, request.roleCodes());
        }
    }

    private void applyUser(SysUser user, UserDtos.UserSaveRequest request) {
        user.setRealName(request.realName());
        user.setPhone(request.phone());
        user.setStatus(StringUtils.hasText(request.status()) ? request.status() : "ACTIVE");
        user.setOwnerId(request.ownerId());
        user.setExternalFlag(request.externalFlag() == null ? 0 : request.externalFlag());
        user.setRemark(request.remark());
    }

    private void assignRoles(Long userId, List<String> roleCodes) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleCodes == null || roleCodes.isEmpty()) {
            return;
        }
        for (String roleCode : roleCodes.stream().distinct().toList()) {
            SysRole role = roleMapper.selectByCode(roleCode);
            if (role == null) {
                continue;
            }
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(role.getId());
            userRoleMapper.insert(userRole);
        }
    }

    @Transactional
    public void deleteUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        if ("admin".equals(user.getUsername())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "内置管理员账号不允许删除");
        }
        userMapper.deleteById(id);
    }

    public List<UserDtos.RoleView> roles() {
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId)).stream()
                .map(role -> UserDtos.RoleView.builder()
                        .id(role.getId())
                        .code(role.getCode())
                        .name(role.getName())
                        .remark(role.getRemark())
                        .permissionIds(permissionMapper.selectPermissionIdsByRoleId(role.getId()))
                        .build())
                .toList();
    }

    @Transactional
    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        SysRole role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        if (permissionIds == null) {
            return;
        }
        for (Long permissionId : permissionIds.stream().distinct().toList()) {
            SysRolePermission entity = new SysRolePermission();
            entity.setRoleId(roleId);
            entity.setPermissionId(permissionId);
            rolePermissionMapper.insert(entity);
        }
    }

    public List<UserDtos.PermissionView> permissions() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                        .orderByAsc(SysPermission::getSortNo).orderByAsc(SysPermission::getId))
                .stream().map(item -> UserDtos.PermissionView.builder()
                        .id(item.getId())
                        .code(item.getCode())
                        .name(item.getName())
                        .type(item.getType())
                        .parentId(item.getParentId())
                        .path(item.getPath())
                        .sortNo(item.getSortNo())
                        .build())
                .toList();
    }
}
