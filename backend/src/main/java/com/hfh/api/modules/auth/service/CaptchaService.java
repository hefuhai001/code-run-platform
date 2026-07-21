package com.hfh.api.modules.auth.service;

import cn.dev33.satoken.util.SaResult;
import com.hfh.api.modules.auth.dto.EmailCodeDTO;
import com.hfh.api.modules.auth.dto.SliderCaptchaVO;
import com.hfh.api.modules.auth.dto.SliderVerifyDTO;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.time.Duration;
import java.util.Base64;
import java.util.Random;
import java.util.UUID;

/**
 * 验证码服务
 * 处理滑块验证码生成/校验、邮箱验证码发送/校验
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CaptchaService {

    private final StringRedisTemplate redisTemplate;
    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String mailFrom;

    @Value("${spring.mail.from-name:Code Run Platform}")
    private String mailFromName;

    private static final int WIDTH = 280;
    private static final int HEIGHT = 155;
    private static final int PIECE_SIZE = 50;
    private static final int TOLERANCE = 5;
    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);
    private static final Duration EMAIL_CODE_TTL = Duration.ofMinutes(5);
    private static final Duration EMAIL_LIMIT_TTL = Duration.ofSeconds(60);

    private final Random random = new Random();

    /**
     * 生成滑块验证码
     */
    public SaResult generateSliderCaptcha() {
        int targetX = 55 + random.nextInt(160);
        int targetY = 40 + random.nextInt(60);

        BufferedImage original = createBackgroundImage();
        BufferedImage sliderImage = extractSliderPiece(original, targetX, targetY);
        BufferedImage backgroundImage = createBackgroundWithHole(original, targetX, targetY);

        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set("captcha:slider:" + token, String.valueOf(targetX), CAPTCHA_TTL);

        SliderCaptchaVO vo = new SliderCaptchaVO();
        vo.setToken(token);
        vo.setBackgroundImage("data:image/png;base64," + imageToBase64(backgroundImage));
        vo.setSliderImage("data:image/png;base64," + imageToBase64(sliderImage));
        vo.setSliderY(targetY);
        return SaResult.data(vo);
    }

    /**
     * 校验滑块位置
     */
    public SaResult verifySlider(SliderVerifyDTO dto) {
        String redisKey = "captcha:slider:" + dto.getToken();
        String targetXStr = redisTemplate.opsForValue().get(redisKey);
        if (targetXStr == null) {
            return SaResult.error().setCode(400).setMsg("验证已过期，请重新获取");
        }

        int targetX = Integer.parseInt(targetXStr);
        redisTemplate.delete(redisKey);

        if (Math.abs(dto.getPosition() - targetX) > TOLERANCE) {
            return SaResult.error().setCode(400).setMsg("滑块验证失败，请重试");
        }

        String verifiedToken = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set("captcha:verified:" + verifiedToken, "1", CAPTCHA_TTL);
        return SaResult.data(verifiedToken);
    }

    /**
     * 发送邮箱验证码
     */
    public SaResult sendEmailCode(EmailCodeDTO dto) {
        String verifiedKey = "captcha:verified:" + dto.getCaptchaToken();
        String verified = redisTemplate.opsForValue().get(verifiedKey);
        if (verified == null) {
            return SaResult.error().setCode(400).setMsg("滑块验证已过期，请重新验证");
        }
        redisTemplate.delete(verifiedKey);

        String limitKey = "captcha:email:limit:" + dto.getEmail();
        if (Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))) {
            return SaResult.error().setCode(429).setMsg("发送过于频繁，请稍后再试");
        }

        String code = String.format("%06d", random.nextInt(1000000));
        redisTemplate.opsForValue().set("captcha:email:" + dto.getEmail(), code, EMAIL_CODE_TTL);
        redisTemplate.opsForValue().set(limitKey, "1", EMAIL_LIMIT_TTL);

        try {
            sendVerificationEmail(dto.getEmail(), code);
        } catch (Exception e) {
            log.error("发送邮箱验证码失败: email={}, error={}", dto.getEmail(), e.getMessage());
            redisTemplate.delete("captcha:email:" + dto.getEmail());
            redisTemplate.delete(limitKey);
            return SaResult.error().setCode(500).setMsg("验证码发送失败，请稍后重试");
        }

        return SaResult.ok();
    }

    /**
     * 校验邮箱验证码（注册时调用）
     */
    public boolean verifyEmailCode(String email, String code) {
        if (email == null || code == null) {
            return false;
        }
        String redisKey = "captcha:email:" + email;
        String storedCode = redisTemplate.opsForValue().get(redisKey);
        if (storedCode == null) {
            return false;
        }
        if (storedCode.equals(code)) {
            redisTemplate.delete(redisKey);
            return true;
        }
        return false;
    }

    private BufferedImage createBackgroundImage() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color color1 = new Color(180 + random.nextInt(76), 180 + random.nextInt(76), 180 + random.nextInt(76));
        Color color2 = new Color(180 + random.nextInt(76), 180 + random.nextInt(76), 180 + random.nextInt(76));
        GradientPaint gradient = new GradientPaint(0, 0, color1, WIDTH, HEIGHT, color2);
        g2d.setPaint(gradient);
        g2d.fillRect(0, 0, WIDTH, HEIGHT);

        for (int i = 0; i < 20; i++) {
            g2d.setColor(new Color(random.nextInt(256), random.nextInt(256), random.nextInt(256), 40 + random.nextInt(120)));
            int shapeType = random.nextInt(3);
            switch (shapeType) {
                case 0 -> g2d.fillOval(random.nextInt(WIDTH), random.nextInt(HEIGHT), 20 + random.nextInt(60), 20 + random.nextInt(60));
                case 1 -> g2d.fillRect(random.nextInt(WIDTH), random.nextInt(HEIGHT), 20 + random.nextInt(60), 20 + random.nextInt(60));
                case 2 -> {
                    g2d.setStroke(new BasicStroke(2 + random.nextInt(5)));
                    g2d.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT), random.nextInt(WIDTH), random.nextInt(HEIGHT));
                }
            }
        }
        g2d.dispose();
        return image;
    }

    private BufferedImage extractSliderPiece(BufferedImage original, int x, int y) {
        BufferedImage piece = new BufferedImage(PIECE_SIZE, PIECE_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = piece.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        RoundRectangle2D roundRect = new RoundRectangle2D.Float(0, 0, PIECE_SIZE, PIECE_SIZE, 12, 12);
        g2d.setClip(roundRect);
        g2d.drawImage(original, 0, 0, PIECE_SIZE, PIECE_SIZE, x, y, x + PIECE_SIZE, y + PIECE_SIZE, null);

        g2d.setClip(null);
        g2d.setColor(new Color(255, 255, 255, 200));
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.draw(roundRect);

        g2d.setColor(new Color(0, 0, 0, 40));
        g2d.setStroke(new BasicStroke(4f));
        g2d.draw(roundRect);

        g2d.dispose();
        return piece;
    }

    private BufferedImage createBackgroundWithHole(BufferedImage original, int x, int y) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = image.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2d.drawImage(original, 0, 0, null);

        RoundRectangle2D hole = new RoundRectangle2D.Float(x, y, PIECE_SIZE, PIECE_SIZE, 12, 12);
        g2d.setColor(new Color(0, 0, 0, 100));
        g2d.fill(hole);

        g2d.setColor(new Color(255, 255, 255, 180));
        g2d.setStroke(new BasicStroke(2f));
        g2d.draw(hole);

        g2d.dispose();
        return image;
    }

    private String imageToBase64(BufferedImage image) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("图片转换失败", e);
        }
    }

    private void sendVerificationEmail(String email, String code) throws MessagingException, UnsupportedEncodingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
        helper.setFrom(mailFrom, mailFromName);
        helper.setTo(email);
        helper.setSubject(mailFromName + " - 邮箱验证码");
        helper.setText(
                "<div style='padding:24px;font-family:system-ui,-apple-system,sans-serif;'>" +
                        "<h2 style='margin:0 0 16px;color:#1c1c1e;'>邮箱验证码</h2>" +
                        "<p style='font-size:15px;color:#333;'>您的验证码是：</p>" +
                        "<p style='font-size:32px;font-weight:bold;color:#8e4320;letter-spacing:6px;margin:8px 0;'>" + code + "</p>" +
                        "<p style='font-size:13px;color:#999;'>验证码5分钟内有效，请勿泄露给他人。</p>" +
                        "</div>",
                true
        );
        mailSender.send(mimeMessage);
    }
}
