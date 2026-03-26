package com.example.kombat.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GameStateResponse {
    private String status = "UPDATE_STATE";
    private int p1Budget;
    private int p2Budget;
    private int turn;
    private int currentPlayer; // 1 หรือ 2
    private String message;

    // Getters and Setters
    public GameStateResponse(int p1Budget, int p2Budget, int turn, int currentPlayer, String message) {
        this.p1Budget = p1Budget;
        this.p2Budget = p2Budget;
        this.turn = turn;
        this.currentPlayer = currentPlayer;
        this.message = message;
    }
    // ... (สร้าง Getter/Setter สำหรับทุก Field)
}