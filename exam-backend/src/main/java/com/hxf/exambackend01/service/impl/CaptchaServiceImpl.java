package com.hxf.exambackend01.service.impl;

import com.hxf.exambackend01.common.BusinessException;
import com.hxf.exambackend01.service.CaptchaService;
import com.hxf.exambackend01.vo.CaptchaVO;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图形验证码服务实现。
 *
 * <p>两个关键决定：</p>
 * <ul>
 *   <li><b>答案存在服务端内存里</b>（{@link ConcurrentHashMap}），只把 id 发给前端。
 *       答案不能跟着响应一起下去，否则「看图识字」这一步就白做了。</li>
 *   <li><b>不引入 Redis</b>（本课程约束：MySQL 8 + 无 Redis）。
 *       代价是服务重启后所有未用的验证码失效、多实例部署时互相看不到。</li>
 * </ul>
 */
@Service
public class CaptchaServiceImpl implements CaptchaService {

    /**
     * 字符集：去掉 0/O/o、1/I/l 这些「人眼分不清」的字符。
     * 验证码是给人看的，识别难度不该耗在这种地方。
     */
    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    /** 验证码位数 */
    static final int CODE_LENGTH = 4;
    private static final int WIDTH = 110;
    private static final int HEIGHT = 40;
    /** 有效期：3 分钟。够慢条斯理地看一遍，又短到不适合当「长期口令」用 */
    static final long TTL_MILLIS = 3 * 60 * 1000L;

    /** 存「未使用且未过期」的验证码：id -> 答案条目 */
    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final Random random;

    public CaptchaServiceImpl() {
        this(new Random());
    }

    /** 单元测试可注入固定种子的 Random，使验证码字符可预期 */
    CaptchaServiceImpl(Random random) {
        this.random = random;
    }

    @Override
    public CaptchaVO generate() {
        // 顺手清理过期项：没有定时任务，就在签发时把垃圾带走，避免 Map 无限长大
        purgeExpired();
        String code = randomCode();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        store.put(captchaId, new Entry(code, now() + TTL_MILLIS));

        CaptchaVO vo = new CaptchaVO();
        vo.setCaptchaId(captchaId);
        vo.setImage(draw(code));
        vo.setExpireSeconds((int) (TTL_MILLIS / 1000));
        return vo;
    }

    @Override
    public void verify(String captchaId, String captchaCode) {
        if (captchaId == null || captchaId.trim().isEmpty()
                || captchaCode == null || captchaCode.trim().isEmpty()) {
            throw new BusinessException("请输入验证码");
        }
        // 一次性：先取再删。这样即使这次输错了，这张图也不能再被使用
        Entry entry = store.remove(captchaId);
        if (entry == null) {
            throw new BusinessException("验证码已失效，请点击图片刷新");
        }
        if (now() > entry.expireAt) {
            throw new BusinessException("验证码已过期，请点击图片刷新");
        }
        if (!entry.code.equalsIgnoreCase(captchaCode.trim())) {
            throw new BusinessException("验证码错误");
        }
    }

    /**
     * 生成随机验证码字符串。
     *
     * <p>protected 是留给单元测试的接缝：测试可继承本类并覆盖它，
     * 从而在不暴露答案的前提下验证校验逻辑。</p>
     */
    protected String randomCode() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return builder.toString();
    }

    /** 当前时间（毫秒）。单独抽出便于测试控制过期时刻 */
    protected long now() {
        return System.currentTimeMillis();
    }

    /**
     * 把验证码画成图片（JDK 自带的 AWT，不需要第三方图形库）。
     *
     * <p>干扰线 + 逐字符随机字号与轻微旋转 + 噪点，都是为了「人看得清、脚本不好切」。
     * 这些手段挡不住专业识别，但足以让「对着登录接口猛试密码」的成本高很多。</p>
     */
    private String draw(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // 背景
            g.setColor(new Color(245, 247, 250));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            // 干扰线
            for (int i = 0; i < 6; i++) {
                g.setColor(new Color(150 + random.nextInt(80),
                        150 + random.nextInt(80),
                        150 + random.nextInt(80)));
                g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }
            // 逐个字符：随机字号、随机深色、随机轻微旋转
            int x = 12;
            for (int i = 0; i < code.length(); i++) {
                g.setFont(new Font("Arial", Font.BOLD, 26 + random.nextInt(5)));
                g.setColor(new Color(30 + random.nextInt(90),
                        30 + random.nextInt(90),
                        30 + random.nextInt(90)));
                AffineTransform origin = g.getTransform();
                double angle = (random.nextInt(41) - 20) * Math.PI / 180;
                g.rotate(angle, x + 10, 28);
                g.drawString(String.valueOf(code.charAt(i)), x, 29);
                g.setTransform(origin);
                x += 24;
            }
            // 噪点
            for (int i = 0; i < 40; i++) {
                g.setColor(new Color(120 + random.nextInt(100),
                        120 + random.nextInt(100),
                        120 + random.nextInt(100)));
                g.fillRect(random.nextInt(WIDTH), random.nextInt(HEIGHT), 1, 1);
            }
        } finally {
            g.dispose();
        }
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            return "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new BusinessException("验证码生成失败，请重试");
        }
    }

    /** 清理已过期的验证码 */
    private void purgeExpired() {
        long now = now();
        store.entrySet().removeIf(item -> now > item.getValue().expireAt);
    }

    /** 一条验证码记录：正确答案 + 过期时刻 */
    private static class Entry {
        private final String code;
        private final long expireAt;

        private Entry(String code, long expireAt) {
            this.code = code;
            this.expireAt = expireAt;
        }
    }
}
