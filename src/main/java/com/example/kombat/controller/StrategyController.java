package com.example.kombat.controller;

import com.example.kombat.language.parser.Parser;
import com.example.kombat.language.ast.Node;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class StrategyController {

    @PostMapping("/api/validate-strategy")
    public ResponseEntity<?> validateStrategy(@RequestBody Map<String, String> payload) {
        String script = payload.get("script");

        if (script == null || script.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("valid", false, "error", "Strategy is empty"));
        }

        try {
            // ลองโยนเข้า Parser ของคุณ
            Parser parser = new Parser(script);
            Node root = parser.parseStrategy(); // ถ้าโค้ดผิด มันจะ throw RuntimeException ตรงนี้

            // ถ้าผ่านถึงบรรทัดนี้แปลว่า Syntax ถูกต้อง 100%
            return ResponseEntity.ok(Map.of("valid", true, "message", "Syntax is correct!"));

        } catch (RuntimeException e) {
            // ถ้าพัง ให้จับ Error แล้วส่งข้อความกลับไปบอกผู้เล่น
            return ResponseEntity.ok(Map.of("valid", false, "error", e.getMessage()));
        }
    }
}