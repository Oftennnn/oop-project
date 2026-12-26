package com.example.kombat.model;
import lombok.Data;

/** /app/create-room และ /app/join-room : mode = duel | solitaire | auto (ใช้ตอนสร้างห้อง) */
@Data
public class RoomRequest {
    private String roomId;
    private String mode;
}
