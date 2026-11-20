package com.example.kombat.dto;

import java.util.List;

/**
 * สถานะปัจจุบันของห้อง สำหรับหน้าเว็บที่เพิ่งรีเฟรชแล้วต้องกลับเข้าห้องเดิม
 * mode          = duel | solitaire | auto
 * guestJoined   = duel: ผู้เล่น 2 เข้าห้องแล้วหรือยัง
 * proposedKinds = duel: ชนิดที่ผู้เล่น 1 เสนอ รอผู้เล่น 2 ยืนยัน (null = ยังไม่ส่ง)
 * state         = สถานะเกม (null = ยังไม่เริ่มแมตช์)
 */
public record RoomSnapshot(String mode, boolean guestJoined, List<KindDTO> proposedKinds, GameStateResponse state) {
}
