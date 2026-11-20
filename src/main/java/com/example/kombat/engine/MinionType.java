package com.example.kombat.engine;

/**
 * ชนิดมินเนี่ยน (ตกลงกันตอน setup และเปลี่ยนไม่ได้ระหว่างเกม)
 * สเปค: แต่ละชนิดมีชื่อ, defense factor (จำนวนเต็ม) และกลยุทธ์
 * HP เริ่มต้นมาจาก init_hp ใน config ไม่ใช่จากชนิด
 */
public class MinionType {

    private final String name;
    private final long defense;

    public MinionType(String name, long defense) {
        this.name = name;
        this.defense = defense;
    }

    public String getName() {
        return name;
    }

    public long getDefense() {
        return defense;
    }
}
