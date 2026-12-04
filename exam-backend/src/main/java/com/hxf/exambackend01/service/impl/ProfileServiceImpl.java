package com.hxf.exambackend01.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.dto.PasswordChangeDTO;
import com.hxf.exambackend01.dto.ProfileUpdateDTO;
import com.hxf.exambackend01.entity.SysRole;
import com.hxf.exambackend01.entity.SysUser;
import com.hxf.exambackend01.entity.SysUserRole;
import com.hxf.exambackend01.mapper.SysRoleMapper;
import com.hxf.exambackend01.mapper.SysUserMapper;
import com.hxf.exambackend01.mapper.SysUserRoleMapper;
import com.hxf.exambackend01.service.ProfileService;
import com.hxf.exambackend01.vo.ProfileVO;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 个人信息与密码修改：管理员、教师、学生三端共用 */
@Service
public class ProfileServiceImpl implements ProfileService {

    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;
    private final SysRoleMapper sysRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public ProfileServiceImpl(SysUserMapper sysUserMapper,
                              SysUserRoleMapper sysUserRoleMapper,
                              SysRoleMapper sysRoleMapper,
                              PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public ProfileVO get() {
        return toVO(currentUser());
    }

    @Override
    public ProfileVO update(ProfileUpdateDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getRealName())) {
            throw new BusinessException("姓名不能为空");
        }
        String realName = dto.getRealName().trim();
        if (realName.length() > 50) {
            throw new BusinessException("姓名不能超过 50 个字");
        }
        SysUser user = currentUser();
        user.setRealName(realName);
        sysUserMapper.updateById(user);
        return toVO(user);
    }

    @Override
    public void changePassword(PasswordChangeDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getOldPassword())
                || !StringUtils.hasText(dto.getNewPassword())) {
            throw new BusinessException("旧密码和新密码都不能为空");
        }
        String newPassword = dto.getNewPassword().trim();
        if (newPassword.length() < 6 || newPassword.length() > 20) {
            throw new BusinessException("新密码长度必须在 6~20 位之间");
        }
        SysUser user = currentUser();
        // 兼容第 2 周的明文密码；BCrypt 密文走 matches
        boolean oldOk = passwordEncoder.matches(dto.getOldPassword(), user.getPassword())
                || dto.getOldPassword().equals(user.getPassword());
        if (!oldOk) {
            throw new BusinessException("旧密码不正确");
        }
        if (dto.getOldPassword().equals(newPassword)) {
            throw new BusinessException("新密码不能与旧密码相同");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserMapper.updateById(user);
    }

    private SysUser currentUser() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (!(principal instanceof String username)) {
            throw new BusinessException("登录已失效，请重新登录");
        }
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        return user;
    }

    private ProfileVO toVO(SysUser user) {
        ProfileVO vo = new ProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        SysUserRole relation = sysUserRoleMapper.selectOne(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()).last("limit 1"));
        if (relation != null) {
            SysRole role = sysRoleMapper.selectById(relation.getRoleId());
            if (role != null) {
                vo.setRole(role.getRoleCode());
                vo.setRoleName(role.getRoleName());
            }
        }
        return vo;
    }
}
