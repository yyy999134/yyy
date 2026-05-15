package com.example.stock.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;

@Slf4j
@Service
public class CaptchaService {

    private static final Map<String, String> CAPTCHA_STORE = new HashMap<>();

    private static final String CAPTCHA_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int CODE_LENGTH = 4;

    public String generateCaptcha() {
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        String code = generateCode();
        CAPTCHA_STORE.put(captchaId, code.toLowerCase());
        log.info("Generated captcha ID: {}, code: {}", captchaId, code);
        return captchaId;
    }

    public byte[] generateCaptchaImage(String captchaId) throws IOException {
        String code = CAPTCHA_STORE.get(captchaId);
        if (code == null) {
            throw new IllegalArgumentException("Invalid captcha ID");
        }

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        g.setColor(Color.WHITE);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Arial", Font.BOLD, 24));
        Random random = new Random();

        for (int i = 0; i < CODE_LENGTH; i++) {
            String ch = String.valueOf(code.charAt(i));
            int x = 20 + i * 25;
            int y = 28;

            Color color = new Color(20 + random.nextInt(100), 20 + random.nextInt(100), 20 + random.nextInt(100));
            g.setColor(color);

            double angle = (random.nextDouble() - 0.5) * 0.3;
            g.rotate(angle, x, y);

            g.drawString(ch, x, y);

            g.rotate(-angle, x, y);
        }

        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(random.nextInt(200), random.nextInt(200), random.nextInt(200)));
            int x1 = random.nextInt(WIDTH);
            int y1 = random.nextInt(HEIGHT);
            int x2 = random.nextInt(WIDTH);
            int y2 = random.nextInt(HEIGHT);
            g.drawLine(x1, y1, x2, y2);
        }

        for (int i = 0; i < 30; i++) {
            g.setColor(new Color(random.nextInt(255), random.nextInt(255), random.nextInt(255)));
            int x = random.nextInt(WIDTH);
            int y = random.nextInt(HEIGHT);
            g.fillRect(x, y, 1, 1);
        }

        g.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    public boolean validateCaptcha(String captchaId, String userInput) {
        String storedCode = CAPTCHA_STORE.get(captchaId);
        if (storedCode == null) {
            return false;
        }
        boolean valid = storedCode.equalsIgnoreCase(userInput);
        if (valid) {
            CAPTCHA_STORE.remove(captchaId);
        }
        return valid;
    }

    private String generateCode() {
        Random random = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CAPTCHA_CHARS.charAt(random.nextInt(CAPTCHA_CHARS.length())));
        }
        return code.toString();
    }

    public void cleanupExpiredCaptchas() {
        if (CAPTCHA_STORE.size() > 1000) {
            CAPTCHA_STORE.clear();
        }
    }
}