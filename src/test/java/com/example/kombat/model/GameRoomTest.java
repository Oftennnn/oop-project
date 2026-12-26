package com.example.kombat.model;

import com.example.kombat.dto.KindDTO;
import com.example.kombat.engine.GameConfig;
import com.example.kombat.engine.GameState;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** การตั้งค่าชนิดมินเนี่ยนตอน setup (สเปค: 1-5 ชนิด, ชื่อ, defense, กลยุทธ์) */
class GameRoomTest {

    private static KindDTO kind(String name, long def, String strategy) {
        return new KindDTO(name, def, strategy);
    }

    @Test
    void acceptsOneToFiveKindsAndTrimsNames() {
        List<KindDTO> ok = GameRoom.validateKinds(List.of(kind("  Elephant ", 3, "done")));
        assertThat(ok.get(0).name()).isEqualTo("Elephant");

        assertThatThrownBy(() -> GameRoom.validateKinds(List.of()))
                .hasMessageContaining("between 1 and 5");
        assertThatThrownBy(() -> GameRoom.validateKinds(Collections.nCopies(6, kind("x", 1, "done"))))
                .hasMessageContaining("between 1 and 5");
    }

    @Test
    void rejectsBadKinds() {
        assertThatThrownBy(() -> GameRoom.validateKinds(List.of(kind(" ", 1, "done"))))
                .hasMessageContaining("name is empty");
        assertThatThrownBy(() -> GameRoom.validateKinds(List.of(kind("A", 1, "done"), kind("A", 2, "done"))))
                .hasMessageContaining("used twice");
        assertThatThrownBy(() -> GameRoom.validateKinds(List.of(kind("A", -1, "done"))))
                .hasMessageContaining("defense");
        assertThatThrownBy(() -> GameRoom.validateKinds(List.of(kind("A", 1, ""))))
                .hasMessageContaining("strategy is empty");
        assertThatThrownBy(() -> GameRoom.validateKinds(List.of(kind("A", 1, "move left"))))
                .hasMessageContaining("Minion Type 1 (A)")
                .hasMessageContaining("Syntax error");
    }

    @Test
    void startGameRegistersKindsInOrderWithTheirStrategy() {
        GameRoom room = new GameRoom("R", GameRoom.Mode.DUEL);
        GameState gs = room.startGame(new GameConfig(), List.of(kind("B", 2, "done"), kind("A", 1, "move up")));
        assertThat(gs.getMinionTypes().keySet()).containsExactly("B", "A");
        assertThat(gs.getMinionTypes().get("A").getDefense()).isEqualTo(1);
        assertThat(gs.getMinionTypes().get("A").getProgram()).isNotNull();
        assertThat(room.getGame()).isSameAs(gs);
    }

    @Test
    void botPlayersPerMode() {
        assertThat(new GameRoom("R", GameRoom.Mode.DUEL).isBot(2)).isFalse();
        assertThat(new GameRoom("R", GameRoom.Mode.SOLITAIRE).isBot(1)).isFalse();
        assertThat(new GameRoom("R", GameRoom.Mode.SOLITAIRE).isBot(2)).isTrue();
        assertThat(new GameRoom("R", GameRoom.Mode.AUTO).isBot(1)).isTrue();
        assertThat(GameRoom.parseMode(null)).isEqualTo(GameRoom.Mode.DUEL);
        assertThat(GameRoom.parseMode("solitaire")).isEqualTo(GameRoom.Mode.SOLITAIRE);
    }
}
