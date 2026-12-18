package com.hxf.exambackend01.controller;

import com.hxf.exambackend01.common.R;
import com.hxf.exambackend01.common.AuditLog;
import com.hxf.exambackend01.dto.PasswordChangeDTO;
import com.hxf.exambackend01.dto.ProfileUpdateDTO;
import com.hxf.exambackend01.service.ProfileService;
import com.hxf.exambackend01.vo.ProfileVO;
import org.springframework.web.bind.annotation.*;

/** 个人信息：管理员、教师、学生三种角色都可以调用 */
@RestController
@RequestMapping("/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public R<ProfileVO> get() {
        return R.success(profileService.get());
    }

    @PutMapping
    @AuditLog(module = "个人信息", action = "修改个人信息")
    public R<ProfileVO> update(@RequestBody ProfileUpdateDTO dto) {
        return R.success(profileService.update(dto));
    }

    @PutMapping("/password")
    @AuditLog(module = "个人信息", action = "修改密码")
    public R<Void> changePassword(@RequestBody PasswordChangeDTO dto) {
        profileService.changePassword(dto);
        return R.success();
    }
}
