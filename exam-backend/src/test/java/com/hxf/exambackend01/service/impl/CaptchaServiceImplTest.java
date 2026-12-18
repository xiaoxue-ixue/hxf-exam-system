package com.hxf.exambackend01.service.impl;

import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.vo.CaptchaVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证码服务的单元测试（纯单元：不启动 Spring、不连数据库）。
 *
 * <p>答案按设计不对外暴露，所以「正确字符能通过」没法用真实随机码来写。
 * 测试继承本类并覆写 {@link CaptchaServiceImpl#randomCode()} 返回固定码：
 * 测试知道答案，生产代码仍然不泄露答案。</p>
 */
class CaptchaServiceImplTest {

    /** 固定码版本：让测试能构造出「已知正确答案」的验证码 */
    private static class FixedCodeCaptchaService extends CaptchaServiceImpl {
        @Override
        protected String randomCode() {
            return "ABCD";
        }
    }

    /** 可控时钟版本：验证过期分支与过期清理 */
    private static class ControlledTimeCaptchaService extends FixedCodeCaptchaService {
        private long currentTime = 1_000_000L;

        @Override
        protected long now() {
            return currentTime;
        }

        void advance(long millis) {
            currentTime += millis;
        }
    }

    @Test
    @DisplayName("签发：返回 id、base64 图片、180 秒有效期")
    void generate() {
        CaptchaVO vo = new CaptchaServiceImpl().generate();
        assertNotNull(vo.getCaptchaId());
        assertEquals(32, vo.getCaptchaId().length(), "id 是去掉横线的 UUID");
        assertTrue(vo.getImage().startsWith("data:image/png;base64,"),
                "图片要能直接给 img 的 src");
        assertEquals(180, vo.getExpireSeconds());
    }

    @Test
    @DisplayName("签发两次的 id 不同（不能用可预测的编号）")
    void generateTwiceGivesDifferentIds() {
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        assertNotEquals(service.generate().getCaptchaId(), service.generate().getCaptchaId());
    }

    @Test
    @DisplayName("校验通过：正确字符（含大小写不同）都能过")
    void verifyCorrectCode() {
        CaptchaServiceImpl service = new FixedCodeCaptchaService();
        CaptchaVO first = service.generate();
        service.verify(first.getCaptchaId(), "ABCD");
        CaptchaVO second = service.generate();
        service.verify(second.getCaptchaId(), "abcd");
    }

    @Test
    @DisplayName("校验失败：字符错误抛出验证码错误")
    void verifyWrongCode() {
        CaptchaServiceImpl service = new FixedCodeCaptchaService();
        CaptchaVO vo = service.generate();
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.verify(vo.getCaptchaId(), "ABCE"));
        assertEquals("验证码错误", e.getMessage());
    }

    @Test
    @DisplayName("一次性：同一张验证码只能用一次，第二次即失效")
    void verifyOnlyOnce() {
        CaptchaServiceImpl service = new FixedCodeCaptchaService();
        CaptchaVO vo = service.generate();
        // 第一次输错——这张图已经作废
        assertThrows(BusinessException.class, () -> service.verify(vo.getCaptchaId(), "XXXX"));
        // 第二次即使输对，也必须报「已失效」：实现必须是「先取再删」
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.verify(vo.getCaptchaId(), "ABCD"));
        assertEquals("验证码已失效，请点击图片刷新", e.getMessage());
    }

    @Test
    @DisplayName("未取过图（未知 id）直接校验：报告失效")
    void verifyUnknownId() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> new CaptchaServiceImpl().verify("not-exists", "ABCD"));
        assertEquals("验证码已失效，请点击图片刷新", e.getMessage());
    }

    @Test
    @DisplayName("参数为空：提示请输入验证码")
    void verifyBlankInput() {
        CaptchaServiceImpl service = new CaptchaServiceImpl();
        CaptchaVO vo = service.generate();
        assertEquals("请输入验证码",
                assertThrows(BusinessException.class,
                        () -> service.verify(null, "ABCD")).getMessage());
        assertEquals("请输入验证码",
                assertThrows(BusinessException.class,
                        () -> service.verify("  ", "ABCD")).getMessage());
        assertEquals("请输入验证码",
                assertThrows(BusinessException.class,
                        () -> service.verify(vo.getCaptchaId(), "  ")).getMessage());
        assertEquals("请输入验证码",
                assertThrows(BusinessException.class,
                        () -> service.verify(vo.getCaptchaId(), null)).getMessage());
    }

    @Test
    @DisplayName("过期边界：恰好 180 秒仍有效，多 1 毫秒即过期")
    void verifyExpiryBoundary() {
        ControlledTimeCaptchaService service = new ControlledTimeCaptchaService();
        CaptchaVO stillValid = service.generate();
        service.advance(CaptchaServiceImpl.TTL_MILLIS);
        // 过期判断是 now > expireAt，恰好到期仍有效
        service.verify(stillValid.getCaptchaId(), "ABCD");

        CaptchaVO expired = service.generate();
        service.advance(CaptchaServiceImpl.TTL_MILLIS + 1);
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.verify(expired.getCaptchaId(), "ABCD"));
        assertEquals("验证码已过期，请点击图片刷新", e.getMessage());
    }

    @Test
    @DisplayName("签发新验证码时清理过期项：旧 id 变为已失效")
    void generatePurgesExpiredEntries() {
        ControlledTimeCaptchaService service = new ControlledTimeCaptchaService();
        CaptchaVO old = service.generate();
        service.advance(CaptchaServiceImpl.TTL_MILLIS + 1);
        service.generate();
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.verify(old.getCaptchaId(), "ABCD"));
        assertEquals("验证码已失效，请点击图片刷新", e.getMessage());
    }
}
