package com.example.kombat.config;

import com.example.kombat.engine.GameConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * โหลดไฟล์ config ของเกมครั้งเดียวตอนเริ่มเซิร์ฟเวอร์
 * - ถ้าตั้ง property kombat.config=<path> จะอ่านไฟล์นั้น
 * - ไม่งั้นอ่าน config.txt ใน classpath (src/main/resources/config.txt)
 * - ถ้าอ่านไม่ได้เลย ใช้ค่าเริ่มต้นตามสเปค
 */
@Configuration
public class GameConfigLoader {

    @Bean
    public GameConfig gameConfig(@Value("${kombat.config:}") String externalPath) {
        GameConfig config;
        try {
            if (!externalPath.isBlank()) {
                config = GameConfig.fromFile(Path.of(externalPath));
                System.out.println("⚙️ Loaded game config from " + externalPath);
            } else {
                try (Reader r = new InputStreamReader(
                        new ClassPathResource("config.txt").getInputStream(), StandardCharsets.UTF_8)) {
                    config = GameConfig.parse(r);
                }
                System.out.println("⚙️ Loaded game config from classpath config.txt");
            }
        } catch (Exception e) {
            System.out.println("⚠️ อ่านไฟล์ config ไม่ได้ (" + e.getMessage() + ") ใช้ค่าเริ่มต้นตามสเปค");
            config = new GameConfig();
        }
        System.out.println("⚙️ " + config);
        return config;
    }
}
