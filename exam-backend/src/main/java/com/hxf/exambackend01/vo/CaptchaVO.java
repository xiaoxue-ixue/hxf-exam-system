package com.hxf.exambackend01.vo;

import lombok.Data;

/**
 * 图形验证码。
 *
 * <p>返回的是图片本身（base64 编码的 PNG），不是图片地址：验证码是一次性的临时资源，
 * 存成文件再让前端去取反而要处理「文件什么时候删」。正确答案留在服务端，
 * 这里只下发标识。</p>
 */
@Data
public class CaptchaVO {

    /**
     * 验证码标识。前端登录时把 id 与用户填的字符一起回传，
     * 后端凭 id 取出正确答案比对——正确答案本身不下发给前端。
     */
    private String captchaId;

    /** 图片：形如 data:image/png;base64,iVBORw0KG...，可直接放进 img 的 src */
    private String image;

    /** 有效期（秒），供前端提示「验证码已过期，请点击图片刷新」 */
    private Integer expireSeconds;
}
