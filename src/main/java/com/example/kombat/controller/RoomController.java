package com.example.kombat.controller;

import com.example.kombat.dto.GameStateResponse;
import com.example.kombat.dto.RoomSnapshot;
import com.example.kombat.model.GameRoom;
import com.example.kombat.service.RoomRegistry;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** ให้หน้าเว็บที่รีเฟรชดึงสถานะห้องเดิมกลับมา (อ่านอย่างเดียว) */
@RestController
public class RoomController {

    private final RoomRegistry rooms;

    public RoomController(RoomRegistry rooms) {
        this.rooms = rooms;
    }

    @GetMapping("/api/rooms/{roomId}")
    public ResponseEntity<RoomSnapshot> snapshot(@PathVariable String roomId) {
        GameRoom room = rooms.get(roomId);
        if (room == null) return ResponseEntity.notFound().build();
        synchronized (room) {
            GameStateResponse state = room.getGame() == null ? null
                    : GameStateResponse.of(room.getGame(), "UPDATE_STATE", null);
            return ResponseEntity.ok(new RoomSnapshot(room.getMode().name().toLowerCase(),
                    room.isGuestJoined(), room.getProposedKinds(), state));
        }
    }
}
