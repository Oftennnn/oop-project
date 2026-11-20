package com.example.kombat.dto;

/** แจ้งผู้เล่นว่าคำสั่งถูกปฏิเสธ (หน้าเว็บแสดงเฉพาะคนที่ player ตรงกัน) */
public record ErrorResponse(String status, int player, String message) {
    public static ErrorResponse of(int player, String message) {
        return new ErrorResponse("ERROR", player, message);
    }
}
