package com.example.kombat.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * บอทสำหรับโหมด solitaire / auto (สเปคไม่ได้กำหนดวิธีเล่นของบอท)
 * กติกาแบบง่าย (ตกลงกับผู้ใช้แล้ว):
 * 1) ถ้าช่อง spawn ของตัวเองเต็มหมด และยัง spawn ได้ และงบพอ => ซื้อ hex ติดกันแบบสุ่ม 1 ช่อง
 * 2) ถ้างบพอ (หรือเป็น free spawn ตอน setup) => spawn ชนิดสุ่ม ลงช่อง spawn ว่างแบบสุ่ม
 * 3) จบเทิร์น (มินเนี่ยนของบอทรันกลยุทธ์ตามปกติ)
 * บอทเรียกเมธอดเดียวกับผู้เล่นคน จึงต้องทำตามกติกาเหมือนกันทุกอย่าง
 */
public final class Bot {

    private Bot() {
    }

    /** เล่น 1 เทิร์นของผู้เล่น p ให้จบ แล้วคืนข้อความสำหรับ log */
    public static String playTurn(GameState gs, Player p, Random rnd) {
        if (gs.getCurrentPlayer() != p) throw new GameRuleException("It's not the bot's turn.");
        GameConfig cfg = gs.getConfig();
        int number = gs.numberOf(p);
        List<String> did = new ArrayList<>();

        boolean setup = gs.getPhase() == GameState.Phase.SETUP;
        boolean canStillSpawn = gs.spawnsLeft(p) > 0;

        // 1) ซื้อ hex เฉพาะตอนที่ช่อง spawn เต็ม
        if (!setup && canStillSpawn && gs.freeSpawnHexes(p).isEmpty()
                && p.getBudget() >= cfg.getHexPurchaseCost()) {
            List<int[]> options = gs.purchasableHexes(p);
            if (!options.isEmpty()) {
                int[] h = options.get(rnd.nextInt(options.size()));
                gs.buyHex(p, h[0], h[1]);
                did.add("bought hex (" + (h[0] + 1) + ", " + (h[1] + 1) + ")");
            }
        }

        // 2) spawn ถ้าทำได้
        if (canStillSpawn && (setup || p.getBudget() >= cfg.getSpawnCost())) {
            List<int[]> free = gs.freeSpawnHexes(p);
            List<String> kinds = new ArrayList<>(gs.getMinionTypes().keySet());
            if (!free.isEmpty() && !kinds.isEmpty()) {
                int[] h = free.get(rnd.nextInt(free.size()));
                String kind = kinds.get(rnd.nextInt(kinds.size()));
                gs.spawn(p, kind, h[0], h[1]);
                did.add("spawned " + kind + " at (" + (h[0] + 1) + ", " + (h[1] + 1) + ")");
            }
        }

        // 3) จบเทิร์น
        gs.endTurn(p);

        String action = did.isEmpty() ? "" : String.join(", ", did) + " and ";
        String message = "Player " + number + " (bot) " + action + "ended the turn.";
        if (gs.isOver()) message += " Game over: " + gs.getEndReason();
        return message;
    }
}
