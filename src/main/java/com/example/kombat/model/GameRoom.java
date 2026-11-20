package com.example.kombat.model;

import com.example.kombat.dto.KindDTO;
import com.example.kombat.engine.GameConfig;
import com.example.kombat.engine.GameRuleException;
import com.example.kombat.engine.GameState;
import com.example.kombat.engine.MinionType;
import com.example.kombat.language.parser.Parser;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * ห้องเกม 1 ห้อง: โหมด, การ setup ชนิดมินเนี่ยน และ GameState (สร้างเมื่อตกลงชนิดกันเสร็จ)
 * duel      = คน vs คน (2 เครื่อง)
 * solitaire = คน (ผู้เล่น 1) vs บอท (ผู้เล่น 2)
 * auto      = บอท vs บอท (คนแค่ตั้งค่าชนิด/กลยุทธ์)
 */
public class GameRoom {

    public enum Mode { DUEL, SOLITAIRE, AUTO }

    public static final int MIN_KINDS = 1;
    public static final int MAX_KINDS = 5;

    private final String id;
    private final Mode mode;
    private boolean guestJoined = false;
    private List<KindDTO> proposedKinds = null;   // duel: ผู้เล่น 1 เสนอ รอผู้เล่น 2 ยืนยัน
    private GameState game = null;
    private boolean botTurnScheduled = false;     // กันการตั้งเวลาเทิร์นบอทซ้ำ
    private final Random random = new Random();    // การสุ่มของบอทในห้องนี้

    public GameRoom(String id, Mode mode) {
        this.id = id;
        this.mode = mode;
    }

    /** แปลงชื่อโหมดจากหน้าเว็บ (ไม่ระบุ = duel) */
    public static Mode parseMode(String s) {
        if (s == null || s.isBlank()) return Mode.DUEL;
        try {
            return Mode.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new GameRuleException("Unknown game mode: " + s);
        }
    }

    /** ผู้เล่นคนนี้เป็นบอทหรือไม่ */
    public boolean isBot(int playerNumber) {
        return switch (mode) {
            case DUEL -> false;
            case SOLITAIRE -> playerNumber == 2;
            case AUTO -> true;
        };
    }

    /**
     * ตรวจชนิดมินเนี่ยนตามสเปค: 1-5 ชนิด, ชื่อไม่ว่างและไม่ซ้ำ, defense >= 0, กลยุทธ์ parse ผ่าน
     * @return รายการที่ตัดช่องว่างหัวท้ายชื่อแล้ว
     */
    public static List<KindDTO> validateKinds(List<KindDTO> kinds) {
        if (kinds == null || kinds.size() < MIN_KINDS || kinds.size() > MAX_KINDS)
            throw new GameRuleException("Choose between " + MIN_KINDS + " and " + MAX_KINDS + " minion kinds.");

        List<KindDTO> clean = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < kinds.size(); i++) {
            KindDTO k = kinds.get(i);
            String label = "Minion Type " + (i + 1);
            if (k == null) throw new GameRuleException(label + " is missing.");
            String name = k.name() == null ? "" : k.name().trim();
            if (name.isEmpty()) throw new GameRuleException(label + ": name is empty.");
            if (!names.add(name)) throw new GameRuleException(label + ": name '" + name + "' is used twice.");
            if (k.defense() < 0) throw new GameRuleException(label + ": defense factor must be 0 or more.");
            if (k.strategy() == null || k.strategy().isBlank())
                throw new GameRuleException(label + ": strategy is empty.");
            try {
                new Parser(k.strategy()).parseStrategy();
            } catch (RuntimeException e) {
                throw new GameRuleException(label + " (" + name + "): " + e.getMessage());
            }
            clean.add(new KindDTO(name, k.defense(), k.strategy()));
        }
        return clean;
    }

    /** สร้าง GameState จากชนิดที่ตกลงกันแล้ว */
    public GameState startGame(GameConfig config, List<KindDTO> kinds) {
        GameState gs = new GameState(config);
        for (KindDTO k : kinds) {
            gs.registerMinionType(new MinionType(k.name(), k.defense(), k.strategy()));
        }
        this.game = gs;
        this.proposedKinds = null;
        return gs;
    }

    public String getId() { return id; }
    public Mode getMode() { return mode; }
    public boolean isGuestJoined() { return guestJoined; }
    public void setGuestJoined(boolean guestJoined) { this.guestJoined = guestJoined; }
    public List<KindDTO> getProposedKinds() { return proposedKinds; }
    public void setProposedKinds(List<KindDTO> proposedKinds) { this.proposedKinds = proposedKinds; }
    public GameState getGame() { return game; }
    public boolean isBotTurnScheduled() { return botTurnScheduled; }
    public void setBotTurnScheduled(boolean botTurnScheduled) { this.botTurnScheduled = botTurnScheduled; }
    public Random getRandom() { return random; }
}
