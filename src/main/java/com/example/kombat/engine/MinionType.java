package com.example.kombat.engine;

import com.example.kombat.language.ast.Node;
import com.example.kombat.language.parser.Parser;

/**
 * ชนิดมินเนี่ยน (ตกลงกันตอน setup และเปลี่ยนไม่ได้ระหว่างเกม)
 * สเปค: แต่ละชนิดมีชื่อ, defense factor (จำนวนเต็ม) และกลยุทธ์
 * HP เริ่มต้นมาจาก init_hp ใน config ไม่ใช่จากชนิด
 */
public class MinionType {

    private final String name;
    private final long defense;
    private final String strategy;
    private final Node program;   // กลยุทธ์ที่ parse แล้ว (ต้นไม้ไม่เปลี่ยนค่า ใช้ร่วมกันได้ทุกตัว)

    /**
     * @throws RuntimeException ถ้ากลยุทธ์มี syntax error
     */
    public MinionType(String name, long defense, String strategy) {
        this.name = name;
        this.defense = defense;
        this.strategy = strategy;
        this.program = (strategy == null || strategy.isBlank()) ? null : new Parser(strategy).parseStrategy();
    }

    /** ชนิดที่ไม่มีกลยุทธ์ (ใช้ในเทส) */
    public MinionType(String name, long defense) {
        this(name, defense, null);
    }

    public String getName() {
        return name;
    }

    public long getDefense() {
        return defense;
    }

    public String getStrategy() {
        return strategy;
    }

    /** null ถ้าไม่มีกลยุทธ์ */
    public Node getProgram() {
        return program;
    }
}
