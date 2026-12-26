package com.example.kombat.engine;

/** ผู้เล่นทำสิ่งที่ผิดกติกา (ข้อความนี้ส่งกลับไปแสดงที่หน้าเว็บได้เลย) */
public class GameRuleException extends RuntimeException {
    public GameRuleException(String message) {
        super(message);
    }
}
