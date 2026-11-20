package com.example.kombat.dto;

import com.example.kombat.engine.GameState;
import com.example.kombat.engine.Minion;
import com.example.kombat.engine.MinionType;
import com.example.kombat.engine.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * สถานะเกมทั้งหมดที่ส่งให้หน้าเว็บวาด (หน้าเว็บไม่ต้องคำนวณกติกาเอง)
 * status = "START_MATCH" (ครั้งแรก) หรือ "UPDATE_STATE"
 * พิกัด r, c เป็น 0-based
 */
public record GameStateResponse(
        String status,
        String message,
        String phase,            // SETUP / PLAYING / OVER
        int round,               // 0 = setup
        int currentPlayer,       // 1 หรือ 2
        boolean hasBoughtHex,    // ผู้เล่นปัจจุบันซื้อ hex ในเทิร์นนี้แล้ว
        boolean hasSpawned,      // ผู้เล่นปัจจุบัน spawn ในเทิร์นนี้แล้ว
        List<PlayerInfo> players,
        List<MinionInfo> minions,
        List<HexInfo> spawnable,
        List<KindDTO> kinds,
        boolean gameOver,
        int winner,              // 0 = เสมอ/ยังไม่จบ
        String reason
) {

    public record PlayerInfo(int number, long budget, int turns, long spawnsLeft, int minionCount, long totalHp) {}

    public record MinionInfo(int owner, String type, long hp, long def, int r, int c) {}

    public record HexInfo(int r, int c, int owner) {}

    public static GameStateResponse of(GameState gs, String status, String message) {
        List<PlayerInfo> players = new ArrayList<>();
        List<MinionInfo> minions = new ArrayList<>();
        for (Player p : List.of(gs.getPlayer1(), gs.getPlayer2())) {
            int n = gs.numberOf(p);
            // งบเก็บเป็น double ภายใน แต่แสดงเป็นจำนวนเต็ม (ปัดลง)
            players.add(new PlayerInfo(n, (long) Math.floor(p.getBudget()), p.getTurnCount(),
                    gs.spawnsLeft(p), p.getMinions().size(), gs.totalHp(p)));
            for (Minion m : p.getMinions()) {
                minions.add(new MinionInfo(n, m.getType().getName(), m.getHP(), m.getDefense(), m.getRow(), m.getCol()));
            }
        }

        List<HexInfo> spawnable = new ArrayList<>();
        int size = gs.getBoard().getSize();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                Player owner = gs.getSpawnableOwner(r, c);
                if (owner != null) spawnable.add(new HexInfo(r, c, gs.numberOf(owner)));
            }
        }

        List<KindDTO> kinds = new ArrayList<>();
        for (MinionType t : gs.getMinionTypes().values()) {
            kinds.add(new KindDTO(t.getName(), t.getDefense(), t.getStrategy()));
        }

        int winner = (gs.isOver() && gs.getWinner() != null) ? gs.numberOf(gs.getWinner()) : 0;

        return new GameStateResponse(status, message, gs.getPhase().name(), gs.getRound(),
                gs.numberOf(gs.getCurrentPlayer()), gs.hasBoughtHexThisTurn(), gs.hasSpawnedThisTurn(),
                players, minions, spawnable, kinds, gs.isOver(), winner, gs.getEndReason());
    }
}
