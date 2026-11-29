package com.jubensha.store.common.util;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 图形验证码生成（纯 AWT 实现，零第三方依赖）。
 *
 * <p>输出 4 位数字字母码（剔除 0O1lI 等易混字符）与 PNG Base64（data URL），
 * 答案由调用方写入 KeyValueStore 并设置 TTL，用后即删。</p>
 */
public final class CaptchaGenerator {

    private static final String CHARS = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int WIDTH = 120;
    private static final int HEIGHT = 44;

    private CaptchaGenerator() {
    }

    /** 生成结果：code 为答案，imageBase64 为 data:image/png;base64 格式 */
    public static Captcha generate() {
        StringBuilder code = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            code.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // 浅底
            g.setColor(new Color(240, 237, 255));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            // 干扰线
            for (int i = 0; i < 5; i++) {
                g.setColor(jitter(150, 60));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT),
                        RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT));
            }
            // 字符（随机色 + 轻微旋转）
            Font font = new Font(Font.SANS_SERIF, Font.BOLD, 30);
            g.setFont(font);
            for (int i = 0; i < code.length(); i++) {
                g.setColor(jitter(60, 80));
                double theta = (RANDOM.nextDouble() - 0.5) * 0.5;
                int x = 12 + i * 26;
                int y = 33;
                g.rotate(theta, x, y);
                g.drawString(String.valueOf(code.charAt(i)), x, y);
                g.rotate(-theta, x, y);
            }
            // 前景噪点
            for (int i = 0; i < 30; i++) {
                g.setColor(jitter(120, 80));
                g.fillRect(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT), 2, 2);
            }
        } finally {
            g.dispose();
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", out);
            String base64 = Base64.getEncoder().encodeToString(out.toByteArray());
            return new Captcha(code.toString(), "data:image/png;base64," + base64);
        } catch (Exception e) {
            throw new IllegalStateException("生成图形验证码失败", e);
        }
    }

    /** 在品牌紫附近抖动的颜色 */
    private static Color jitter(int baseR, int spread) {
        return new Color(
                Math.min(255, Math.max(0, baseR + RANDOM.nextInt(spread))),
                Math.min(255, Math.max(0, 90 + RANDOM.nextInt(spread))),
                Math.min(255, Math.max(0, 230 - RANDOM.nextInt(spread))));
    }

    /** 验证码生成结果 */
    public record Captcha(String code, String imageBase64) {
    }
}
