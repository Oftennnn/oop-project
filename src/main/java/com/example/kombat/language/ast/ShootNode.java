package com.example.kombat.language.ast;

import com.example.kombat.engine.Direction;
import com.example.kombat.language.evaluator.Evaluator;

/** shoot <dir> <expenditure> — รายละเอียดค่าใช้จ่ายและดาเมจอยู่ใน GameState.shoot */
public class ShootNode implements Node {
    private final Direction dir;
    private final Node expenditure;

    public ShootNode(Direction dir, Node expenditure) {
        this.dir = dir;
        this.expenditure = expenditure;
    }

    public long eval(Evaluator e) {
        long x = expenditure.eval(e);
        e.getState().shoot(e.getMinion(), dir, x);
        return 0;
    }
}
