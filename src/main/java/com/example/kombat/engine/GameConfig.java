package com.example.kombat.engine;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ค่าตั้งค่าเกมตามสเปค (Configuration file)
 * รูปแบบไฟล์: name=value ต่อบรรทัด ลำดับไม่สำคัญ ค่าเป็น long
 * ถ้าไม่มีคีย์ไหนในไฟล์ จะใช้ค่าจาก Sample configuration file ของสเปค
 */
public class GameConfig {

    // สเปค: กระดาน 8x8 เสมอ (ไม่ได้อยู่ในไฟล์ config)
    public static final int BOARD_SIZE = 8;

    // ค่าเริ่มต้น = Sample configuration file ในสเปค
    private long spawnCost = 100;
    private long hexPurchaseCost = 1000;
    private long initBudget = 10000;
    private long initHp = 100;
    private long turnBudget = 90;
    private long maxBudget = 23456;
    private long interestPct = 5;
    private long maxTurns = 69;
    private long maxSpawns = 47;

    /** ใช้ค่าเริ่มต้นตามสเปคทั้งหมด */
    public GameConfig() {
    }

    /** อ่านไฟล์ config จาก path (ถ้าอ่านไม่ได้ จะ throw ให้ผู้เรียกตัดสินใจ) */
    public static GameConfig fromFile(Path path) throws IOException {
        try (Reader r = Files.newBufferedReader(path)) {
            return parse(r);
        }
    }

    /** แปลงข้อความ name=value เป็น GameConfig; คีย์ที่ไม่รู้จักหรือค่าที่ไม่ใช่ตัวเลขจะถูกข้ามพร้อมเตือน */
    public static GameConfig parse(Reader reader) throws IOException {
        GameConfig c = new GameConfig();
        BufferedReader br = new BufferedReader(reader);
        String line;
        while ((line = br.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) continue;

            int eq = line.indexOf('=');
            if (eq < 0) {
                System.out.println("⚠️ config: ข้ามบรรทัดที่ไม่มี '=': " + line);
                continue;
            }
            String key = line.substring(0, eq).trim();
            long value;
            try {
                value = Long.parseLong(line.substring(eq + 1).trim());
            } catch (NumberFormatException e) {
                System.out.println("⚠️ config: ค่าไม่ใช่ตัวเลข ข้าม: " + line);
                continue;
            }
            // ค่าที่ทำให้เกมเล่นไม่ได้ (เช่น max_spawns=0 วาง minion ฟรีตอน setup ไม่ได้ เกมไม่เริ่ม) => ใช้ค่าตามสเปคแทน
            long min = minimumOf(key);
            if (value < min) {
                System.out.println("⚠️ config: " + key + " ต้องไม่น้อยกว่า " + min + " ข้าม: " + line);
                continue;
            }

            switch (key) {
                case "spawn_cost" -> c.spawnCost = value;
                case "hex_purchase_cost" -> c.hexPurchaseCost = value;
                case "init_budget" -> c.initBudget = value;
                case "init_hp" -> c.initHp = value;
                case "turn_budget" -> c.turnBudget = value;
                case "max_budget" -> c.maxBudget = value;
                case "interest_pct" -> c.interestPct = value;
                case "max_turns" -> c.maxTurns = value;
                case "max_spawns" -> c.maxSpawns = value;
                default -> System.out.println("⚠️ config: ไม่รู้จักคีย์ '" + key + "' ข้าม");
            }
        }
        return c;
    }

    /** ค่าต่ำสุดที่ยอมรับของแต่ละคีย์: ต้องมี HP, มีเทิร์น และ spawn ได้อย่างน้อย 1 ตัว; ที่เหลือห้ามติดลบ */
    private static long minimumOf(String key) {
        return switch (key) {
            case "init_hp", "max_turns", "max_spawns" -> 1;
            default -> 0;
        };
    }

    public long getSpawnCost() { return spawnCost; }
    public long getHexPurchaseCost() { return hexPurchaseCost; }
    public long getInitBudget() { return initBudget; }
    public long getInitHp() { return initHp; }
    public long getTurnBudget() { return turnBudget; }
    public long getMaxBudget() { return maxBudget; }
    public long getInterestPct() { return interestPct; }
    public long getMaxTurns() { return maxTurns; }
    public long getMaxSpawns() { return maxSpawns; }
    public int getBoardSize() { return BOARD_SIZE; }

    /**
     * อัตราดอกเบี้ย (%) ตามสเปค: r = b * log10(m) * ln(t)
     * b = interest_pct, m = งบปัจจุบัน, t = จำนวนเทิร์นของผู้เล่น
     * ถ้า m < 1 ไม่มีดอกเบี้ย (คืน 0)
     */
    public double interestRatePct(double budget, long turnCount) {
        if (budget < 1 || turnCount < 1) return 0;
        return interestPct * Math.log10(budget) * Math.log(turnCount);
    }

    @Override
    public String toString() {
        return "spawn_cost=" + spawnCost + ", hex_purchase_cost=" + hexPurchaseCost
                + ", init_budget=" + initBudget + ", init_hp=" + initHp
                + ", turn_budget=" + turnBudget + ", max_budget=" + maxBudget
                + ", interest_pct=" + interestPct + ", max_turns=" + maxTurns
                + ", max_spawns=" + maxSpawns;
    }
}
