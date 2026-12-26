package com.example.kombat.language.ast;

import com.example.kombat.engine.Direction;
import com.example.kombat.language.evaluator.Evaluator;

/**
 * move <dir> — ค่าใช้จ่าย 1 เสมอ (แม้เดินไม่ได้)
 * ถ้างบไม่พอ การประเมินของเทิร์นนี้จบทันที
 */
public class MoveNode implements Node {
    private final Direction dir;

    public MoveNode(Direction dir) {
        this.dir = dir;
    }

    public long eval(Evaluator e) {
        boolean paid = e.getState().move(e.getMinion(), dir);
        if (!paid) e.halt();
        return 0;
    }
}
