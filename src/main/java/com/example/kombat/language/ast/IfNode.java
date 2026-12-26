package com.example.kombat.language.ast;

import com.example.kombat.language.evaluator.Evaluator;

/** if (e) then s1 else s2 — ค่า > 0 คือจริง, 0 หรือติดลบคือเท็จ */
public class IfNode implements Node {
    private final Node cond, thenPart, elsePart;

    public IfNode(Node cond, Node thenPart, Node elsePart) {
        this.cond = cond;
        this.thenPart = thenPart;
        this.elsePart = elsePart;
    }

    public long eval(Evaluator e) {
        if (cond.eval(e) > 0)
            thenPart.eval(e);
        else
            elsePart.eval(e);
        return 0;
    }
}
