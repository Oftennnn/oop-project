package com.example.kombat.engine;

import com.example.kombat.language.ast.Node;
import com.example.kombat.language.parser.Parser;

import java.util.HashMap;
import java.util.Map;

public class Minion {

    private final MinionType type;
    private final Player owner;
    private long hp;
    private int row;
    private int col;

    // ปกติใช้กลยุทธ์ของชนิด (MinionType); setStrategy ใช้แทนที่เฉพาะตัว (ใช้ในเทส)
    private String strategy;
    private Node program;
    private final Map<String, Long> locals = new HashMap<>(); // ตัวแปร local คงค่าข้ามเทิร์น

    public Minion(MinionType type, Player owner, long hp, int r, int c) {
        this.type = type;
        this.owner = owner;
        this.hp = hp;
        this.row = r;
        this.col = c;
    }

    public void setStrategy(String script) {
        this.strategy = script;
        this.program = null;
    }

    public String getStrategy() {
        return strategy != null ? strategy : type.getStrategy();
    }

    /** คืนกลยุทธ์ที่ parse แล้ว หรือ null ถ้าไม่มีสคริปต์ (syntax error จะ throw RuntimeException) */
    public Node getProgram() {
        if (strategy == null) return type.getProgram();
        if (program == null && !strategy.isBlank()) {
            program = new Parser(strategy).parseStrategy();
        }
        return program;
    }

    public Map<String, Long> getLocals() {
        return locals;
    }

    public MinionType getType() {
        return type;
    }

    public long getDefense() {
        return type.getDefense();
    }

    public long getHP() {
        return hp;
    }

    public void setHP(long hp) {
        this.hp = hp;
    }

    public Player getOwner() {
        return owner;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public void setPosition(int r, int c) {
        row = r;
        col = c;
    }

    /** สเปค: HP น้อยกว่า 1 = ตาย */
    public boolean isDead() {
        return hp < 1;
    }
}
