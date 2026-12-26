package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

/** อ่านค่าตัวแปร (local / global / ตัวแปรพิเศษ) — Evaluator เป็นคนตัดสินว่าเป็นแบบไหน */
public class VarNode implements Node {
    private final String name;

    public VarNode(String name) {
        this.name = name;
    }

    public long eval(Evaluator e) {
        return e.getVar(name);
    }
}
