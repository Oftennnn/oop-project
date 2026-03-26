package com.example.kombat.dto;
import lombok.Data;

@Data
public class MoveDTO {
    private String roomId;
    private int player;
    private int hexX;
    private int hexY;
}