package com.example.kombat.language.ast;

import com.example.kombat.engine.Direction;
import com.example.kombat.language.evaluator.Evaluator;

/** InfoExpression: opponent | ally | nearby <dir> */
public class InfoNode implements Node {

    public enum Kind { OPPONENT, ALLY, NEARBY }

    private final Kind kind;
    private final Direction dir; // ใช้เฉพาะ NEARBY

    public InfoNode(Kind kind, Direction dir) {
        this.kind = kind;
        this.dir = dir;
    }

    public long eval(Evaluator e) {
        return switch (kind) {
            case OPPONENT -> e.getState().opponent(e.getMinion());
            case ALLY -> e.getState().ally(e.getMinion());
            case NEARBY -> e.getState().nearby(e.getMinion(), dir);
        };
    }
}
