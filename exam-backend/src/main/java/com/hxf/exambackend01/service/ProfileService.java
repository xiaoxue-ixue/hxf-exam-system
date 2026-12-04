package com.hxf.exambackend01.service;

import com.hxf.exambackend01.dto.PasswordChangeDTO;
import com.hxf.exambackend01.dto.ProfileUpdateDTO;
import com.hxf.exambackend01.vo.ProfileVO;

/** 个人信息：三种角色共用 */
public interface ProfileService {

    ProfileVO get();

    ProfileVO update(ProfileUpdateDTO dto);

    void changePassword(PasswordChangeDTO dto);
}
