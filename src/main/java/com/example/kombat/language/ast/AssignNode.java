package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

public class AssignNode implements Node {
    private final String name;
    private final Node value;

    public AssignNode(String name, Node value) {
        this.name = name;
        this.value = value;
    }

    public long eval(Evaluator e) {
        e.setVar(name, value.eval(e)); // ถ้าเป็นตัวแปรพิเศษ setVar จะไม่ทำอะไร (no-op)
        return 0;
    }
}
