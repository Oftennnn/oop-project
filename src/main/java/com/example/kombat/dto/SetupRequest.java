package com.example.kombat.dto;

import java.util.List;

/** /app/setup-kinds : ผู้เล่น 1 ส่งชนิดมินเนี่ยนที่ตั้งค่าไว้ */
public record SetupRequest(String roomId, int player, List<KindDTO> kinds) {
}
