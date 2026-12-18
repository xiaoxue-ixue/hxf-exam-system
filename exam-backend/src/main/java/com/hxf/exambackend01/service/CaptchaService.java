package com.hxf.exambackend01.service;

import com.hxf.exambackend01.vo.CaptchaVO;

/**
 * 图形验证码服务：签发验证码、校验验证码。
 */
public interface CaptchaService {

    /** 签发一张新的验证码（同时把正确答案存在服务端） */
    CaptchaVO generate();

    /**
     * 校验验证码。
     *
     * <p>校验是一次性的：无论对错，这张验证码用过即作废。
     * 这样「同一张图反复试」这条捷径就被堵住了。</p>
     */
    void verify(String captchaId, String captchaCode);
}
