package com.example.kombat.dto;

/**
 * คำขอของผู้เล่นระหว่างเกม
 * /app/spawn-minion : roomId, player, typeName, r, c
 * /app/buy-hex      : roomId, player, r, c
 * /app/end-turn     : roomId, player
 * /app/confirm-setup: roomId, player
 * (r, c เป็น 0-based)
 */
public record ActionRequest(String roomId, int player, String typeName, Integer r, Integer c) {
}
