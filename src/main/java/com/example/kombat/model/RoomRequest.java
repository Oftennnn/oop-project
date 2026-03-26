package com.example.kombat.model;
import lombok.Data;
import lombok.Getter;

@Data
@Getter
public class RoomRequest {
    private String roomId;
    private int playerId;
}