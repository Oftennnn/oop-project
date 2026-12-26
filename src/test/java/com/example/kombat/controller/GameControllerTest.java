package com.example.kombat.controller;

import com.example.kombat.engine.GameConfig;
import com.example.kombat.model.GameResponse;
import com.example.kombat.model.GameRoom;
import com.example.kombat.model.RoomRequest;
import com.example.kombat.service.RoomRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** การสร้างห้อง: ห้ามทับห้องที่มีอยู่แล้ว (อาจกำลังเล่นอยู่) */
class GameControllerTest {

    private static RoomRequest create(String id, String mode) {
        RoomRequest r = new RoomRequest();
        r.setRoomId(id);
        r.setMode(mode);
        return r;
    }

    @Test
    void creatingARoomWithAnExistingCodeDoesNotReplaceIt() {
        SimpMessagingTemplate broker = mock(SimpMessagingTemplate.class);
        RoomRegistry rooms = new RoomRegistry();
        GameController controller = new GameController(broker, new GameConfig(), rooms, 0);

        controller.createRoom(create("ABC123", "duel"));
        GameRoom original = rooms.get("ABC123");
        assertThat(original).isNotNull();
        verify(broker).convertAndSend(eq("/topic/room/ABC123"),
                (Object) argThat(p -> p instanceof GameResponse g && "ROOM_CREATED".equals(g.getStatus())));

        controller.createRoom(create("ABC123", "solitaire"));
        assertThat(rooms.get("ABC123")).isSameAs(original);
        assertThat(rooms.get("ABC123").getMode()).isEqualTo(GameRoom.Mode.DUEL);
        verify(broker).convertAndSend(eq("/topic/room/ABC123"),
                (Object) argThat(p -> p instanceof GameResponse g && "ROOM_TAKEN".equals(g.getStatus())));
    }
}
