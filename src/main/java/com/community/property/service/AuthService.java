package com.community.property.service;

import com.community.property.common.BusinessException;
import com.community.property.common.ErrorCode;
import com.community.property.dto.AuthDtos;
import com.community.property.entity.Owner;
import com.community.property.entity.SysUser;
import com.community.property.mapper.OwnerMapper;
import com.community.property.mapper.SysPermissionMapper;
import com.community.property.mapper.SysRoleMapper;
import com.community.property.mapper.SysUserMapper;
import com.community.property.mapper.SysUserRoleMapper;
import com.community.property.entity.SysUserRole;
import com.community.property.enums.RoleCode;
import com.community.property.security.JwtService;
import com.community.property.security.LoginUser;
import com.community.property.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final OwnerMapper ownerMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (DisabledException ex) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        } catch (BadCredentialsException ex) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        SysUser user = userMapper.selectByUsername(request.username());
        if (user == null) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        return buildLoginResponse(user);
    }

    /**
     * 演示用微信登录：不调用真实微信接口，code 用于生成模拟 openid，手机号用于匹配业主
     */
    @Transactional
    public AuthDtos.LoginResponse wechatLogin(AuthDtos.WechatLoginRequest request) {
        String phone = request.phone() == null ? null : request.phone().trim();
        String openid = request.code() != null && !request.code().isBlank()
                ? "mock_openid_" + request.code().trim()
                : "mock_openid_" + phone;
        SysUser user = userMapper.selectByOpenid(openid);
        if (user == null) {
            if (!StringUtils.hasText(phone)) {
                throw new BusinessException(ErrorCode.UNAUTHORIZED, "请授权手机号后再登录");
            }
            Owner owner = ownerMapper.selectByPhone(phone);
            if (owner == null) {
                throw new BusinessException(ErrorCode.OWNER_NOT_FOUND, "该手机号尚未在物业登记，请先联系物业客服");
            }
            user = userMapper.selectByOwnerId(owner.getId());
            if (user == null) {
                user = createOwnerAccount(owner);
            }
            user.setWechatOpenid(openid);
            userMapper.updateById(user);
        }
        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.ACCOUNT_DISABLED);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        return buildLoginResponse(user);
    }

    private SysUser createOwnerAccount(Owner owner) {
        SysUser account = new SysUser();
        account.setUsername("owner_" + owner.getPhone());
        account.setPassword(passwordEncoder.encode("123456"));
        account.setRealName(owner.getName());
        account.setPhone(owner.getPhone());
        account.setStatus("ACTIVE");
        account.setOwnerId(owner.getId());
        account.setExternalFlag(0);
        account.setRemark("微信登录自动创建的业主账号");
        userMapper.insert(account);

        Long roleId = roleMapper.selectByCode(RoleCode.OWNER.name()).getId();
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(account.getId());
        userRole.setRoleId(roleId);
        userRoleMapper.insert(userRole);
        return account;
    }

    public AuthDtos.UserInfo currentUserInfo() {
        LoginUser loginUser = SecurityUtils.currentUser();
        return AuthDtos.UserInfo.builder()
                .id(loginUser.getId())
                .username(loginUser.getUsername())
                .realName(loginUser.getRealName())
                .ownerId(loginUser.getOwnerId())
                .roles(loginUser.getRoles())
                .permissions(List.copyOf(loginUser.getPermissions()))
                .build();
    }

    public void changePassword(AuthDtos.PasswordRequest request) {
        LoginUser loginUser = SecurityUtils.currentUser();
        SysUser user = userMapper.selectById(loginUser.getId());
        if (user == null || !passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.OLD_PASSWORD_ERROR);
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
    }

    private AuthDtos.LoginResponse buildLoginResponse(SysUser user) {
        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        List<String> permissions = permissionMapper.selectCodesByUserId(user.getId());
        String token = jwtService.generateToken(user.getId(), user.getUsername(), roles);
        AuthDtos.UserInfo info = AuthDtos.UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .phone(user.getPhone())
                .ownerId(user.getOwnerId())
                .roles(roles)
                .permissions(permissions)
                .build();
        return AuthDtos.LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpireMinutes() * 60)
                .user(info)
                .build();
    }
}
