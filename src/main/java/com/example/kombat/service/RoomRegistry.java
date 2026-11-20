package com.example.kombat.service;

import com.example.kombat.model.GameRoom;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** ห้องเกมทั้งหมดที่เปิดอยู่ (เก็บในหน่วยความจำ ใช้ร่วมกันระหว่าง controller) */
@Component
public class RoomRegistry {

    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();

    public GameRoom get(String roomId) {
        return roomId == null ? null : rooms.get(roomId);
    }

    public void put(String roomId, GameRoom room) {
        rooms.put(roomId, room);
    }
}
