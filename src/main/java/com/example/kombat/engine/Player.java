package com.example.kombat.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Player {

    private final String name;

    // สเปค: เก็บงบเป็น double เพราะทศนิยมมีผลกับดอกเบี้ย (สคริปต์เห็นเป็นจำนวนเต็ม)
    private double budget;

    // มินเนี่ยนเรียงจากเก่าสุด -> ใหม่สุด (ลำดับการรันกลยุทธ์)
    private final List<Minion> minions = new ArrayList<>();

    // ตัวแปร global ของผู้เล่น (ชื่อขึ้นต้นตัวใหญ่) ใช้ร่วมกันทุกมินเนี่ยน คงค่าข้ามเทิร์น
    private final Map<String, Long> globals = new HashMap<>();

    private int spawnCount = 0;   // จำนวนครั้งที่ spawn ไปแล้ว (รวม free spawn ตอน setup)
    private int turnCount = 0;    // จำนวนเทิร์นที่ผู้เล่นคนนี้เล่นไปแล้ว (ใช้คิดดอกเบี้ย)

    public Player(String name, double budget) {
        this.name = name;
        this.budget = budget;
    }

    public String getName() {
        return name;
    }

    public double getBudget() {
        return budget;
    }

    public void addBudget(double amount) {
        budget += amount;
    }

    public void spendBudget(double amount) {
        budget -= amount;
    }

    public List<Minion> getMinions() {
        return minions;
    }

    public void addMinion(Minion m) {
        minions.add(m);
    }

    public void removeMinion(Minion m) {
        minions.remove(m);
    }

    public Map<String, Long> getGlobals() {
        return globals;
    }

    public int getSpawnCount() {
        return spawnCount;
    }

    public void incrementSpawnCount() {
        spawnCount++;
    }

    public int getTurnCount() {
        return turnCount;
    }

    public void incrementTurnCount() {
        turnCount++;
    }
}
